package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityMob;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.IMob;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.WritableLevelData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;

/** On peaceful {@code EntityMob} took itself away in its update; nothing took a mod's other {@code IMob}s (1.12.2: the masters of a mod's world). */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class PeacefulMobs1122Test {
    /** Hostile by its interface only. */
    public static class Master extends EntityCreature implements IMob {
        public Master(World world) {
            super(world);
        }

        @Override
        public boolean canDespawn() {
            return false;
        }
    }

    public static class Fiend extends EntityMob {
        public Fiend(World world) {
            super(world);
        }

        @Override
        public boolean canDespawn() {
            return false;
        }
    }

    /** The host such a mob has in the game. */
    private static final class Host extends MonsterHost1122 {
        @SuppressWarnings({"unchecked", "rawtypes"})
        Host(Level level) {
            super((EntityType) EntityType.ZOMBIE, level, null);
        }

        /** The game's own tick asks for configuration, which no unit test loads; who leaves on peaceful is decided around it. */
        @Override
        public void mcc$superTick() {}
    }

    @BeforeAll
    @SuppressWarnings("unchecked")
    static void boot() throws ReflectiveOperationException {
        org.kylebeep.legacyconnector.GameForTests.living();
        // the first size of a type is given to the type itself, through a mixin, which a unit test has not
        var sized = org.kylebeep.legacyconnector.core.host.LegacyTypeSize.class.getDeclaredField("SIZED");
        sized.setAccessible(true);
        ((java.util.Set<EntityType<?>>) sized.get(null)).add(EntityType.ZOMBIE);
    }

    private static <T extends Entity> T in(Class<T> type, Difficulty difficulty) throws ReflectiveOperationException {
        BlocksLevel level = BlocksLevel.of(Map.of()).withWorldData();
        var data = level.getLevelData();
        Allocated.set(level, Level.class, "levelData", Proxy.newProxyInstance(PeacefulMobs1122Test.class.getClassLoader(), new Class<?>[] {WritableLevelData.class},
                (p, m, a) -> m.getReturnType() == Difficulty.class ? difficulty : m.invoke(data, a)));
        assertTrue(level.getDifficulty() == difficulty);
        var host = new Host(level);
        T legacy = type.cast(Hosts1122.construct(type, host, level));
        Allocated.set(host, MobHost1122.class, "legacy", legacy);
        org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.bind(legacy, host);
        level.entities.add(host);
        return legacy;
    }

    @Test
    void theHostTakesNoneAway() throws Exception {
        for (Class<? extends Entity> type : java.util.List.of(Master.class, Fiend.class)) {
            var mob = in(type, Difficulty.PEACEFUL);
            mob.mcc$entity.checkDespawn();
            assertFalse(mob.mcc$entity.isRemoved(), type.getSimpleName());
        }
    }

    @Test
    void onlyTheMonsterLeavesByItself() throws Exception {
        var master = in(Master.class, Difficulty.PEACEFUL);
        master.onUpdate();
        assertFalse(master.mcc$entity.isRemoved(), "a mob that is hostile by its interface only stays");
        var fiend = in(Fiend.class, Difficulty.PEACEFUL);
        fiend.onUpdate();
        assertTrue(fiend.mcc$entity.isRemoved(), "a monster leaves");
        var other = in(Fiend.class, Difficulty.NORMAL);
        other.onUpdate();
        assertFalse(other.mcc$entity.isRemoved(), "not on another difficulty");
    }
}
