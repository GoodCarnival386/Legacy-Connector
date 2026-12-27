package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityEvoker;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGuardian;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityIllusionIllager;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's own guardian fires its beam and its own evoker and illusioner cast, as the classes they extend did in 1.12.2. */
class BeamAndSpells1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    public static class Eye extends EntityGuardian {
        EntityLivingBase target;

        public Eye(World world) {
            super(world);
        }

        @Override
        public EntityLivingBase getAttackTarget() {
            return target;
        }

        @Override
        public void setAttackTarget(EntityLivingBase to) {
            target = to;
        }

        @Override
        public boolean canEntityBeSeen(Entity other) {
            return true;
        }
    }

    public static class Struck extends EntityCreature {
        List<String> hits;

        public Struck(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            if (hits != null) hits.add((source.isMagicDamage() ? "magic " : "mob ") + amount);
            return true;
        }
    }

    public static class Summoner extends EntityEvoker {
        EntityLivingBase target;

        public Summoner(World world) {
            super(world);
        }

        @Override
        public EntityLivingBase getAttackTarget() {
            return target;
        }
    }

    public static class Mirror extends EntityIllusionIllager {
        public Mirror(World world) {
            super(world);
        }
    }

    @Test
    void theBeamIsAimedTheWholeTimeAndHurtsTwice() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData();
        var eye = HostedMob1122.in(Eye.class, level);
        var struck = HostedMob1122.in(Struck.class, level);
        struck.hits = new ArrayList<>();
        struck.setPosition(5.0D, 0.0D, 0.0D);
        eye.target = struck;
        int charged = -1;
        for (int tick = 0; tick < 200 && eye.target != null; tick++) {
            eye.tasks.onUpdateTasks();
            if (charged < 0 && eye.hasTargetedEntity()) {
                charged = tick;
                assertSame(struck, eye.getTargetedEntity());
                assertEquals(List.of(), struck.hits);
            }
        }
        assertNull(eye.target, "done with it");
        assertEquals(2, struck.hits.size());
        assertEquals("mob 6.0", struck.hits.get(1));
        assertEquals("magic", struck.hits.get(0).split(" ")[0]);
        for (int tick = 0; tick < 5; tick++) eye.tasks.onUpdateTasks();
        assertEquals(false, eye.hasTargetedEntity());
    }

    private static List<String> names(EntityAITasks tasks) {
        return EntityAITasks.mcc$get$taskEntries(tasks).stream().map(e -> e.priority + " " + e.action.getClass().getSimpleName()).toList();
    }

    @Test
    void theirTasksAreTheOriginals() throws ReflectiveOperationException {
        assertEquals(List.of("4 AIGuardianAttack", "5 EntityAIMoveTowardsRestriction", "7 EntityAIWander", "8 EntityAIWatchClosest", "8 EntityAIWatchClosest", "9 EntityAILookIdle"),
                names(HostedMob1122.of(Eye.class).tasks));
        assertEquals(List.of("0 EntityAISwimming", "1 AICastingSpell", "2 EntityAIAvoidEntity", "4 AISummonSpell", "5 AIAttackSpell", "6 AIWololoSpell", "8 EntityAIWander",
                "9 EntityAIWatchClosest", "10 EntityAIWatchClosest"), names(HostedMob1122.of(Summoner.class).tasks));
        assertEquals(List.of("0 EntityAISwimming", "1 AICastingApell", "4 AIMirriorSpell", "5 AIBlindnessSpell", "6 EntityAIAttackRangedBow", "8 EntityAIWander",
                "9 EntityAIWatchClosest", "10 EntityAIWatchClosest"), names(HostedMob1122.of(Mirror.class).tasks));
    }

    private static List<EvokerFangs> fangs(double targetX) throws ReflectiveOperationException {
        Map<BlockPos, BlockState> ground = new HashMap<>();
        for (int x = -5; x < 25; x++) for (int z = -5; z <= 5; z++) ground.put(new BlockPos(x, 63, z), Blocks.STONE.defaultBlockState());
        var level = BlocksLevel.of(ground).withWorldData().withServer();
        var evoker = HostedMob1122.in(Summoner.class, level);
        var struck = HostedMob1122.in(Struck.class, level);
        evoker.setPosition(0.5D, 64.0D, 0.5D);
        struck.setPosition(targetX, 64.0D, 0.5D);
        evoker.target = struck;
        evoker.new AIAttackSpell().castSpell();
        return level.added.stream().filter(e -> e instanceof EvokerFangs).map(e -> (EvokerFangs) e).toList();
    }

    @Test
    void aRowOfFangsOrTwoRings() throws ReflectiveOperationException {
        var row = fangs(10.5D);
        assertEquals(16, row.size());
        for (int i = 0; i < 16; i++) {
            assertEquals(0.5D + 1.25D * (i + 1), row.get(i).getX(), 0.01D);
            assertEquals(0.5D, row.get(i).getZ(), 0.01D);
            assertEquals(64.0D, row.get(i).getY());
        }
        var rings = fangs(2.5D);
        assertEquals(13, rings.size());
        for (int i = 0; i < 13; i++) assertEquals(i < 5 ? 1.5D : 2.5D, Math.hypot(rings.get(i).getX() - 0.5D, rings.get(i).getZ() - 0.5D), 0.01D);
    }
}
