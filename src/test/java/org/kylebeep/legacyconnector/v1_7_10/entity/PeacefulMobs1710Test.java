package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityMob;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.IMob;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.WritableLevelData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;

/** On peaceful {@code EntityMob} took itself away in its update; nothing took a mod's other {@code IMob}s (1.7.10: the masters of a mod's world). */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class PeacefulMobs1710Test {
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

    /** The host such a mob has in the game; the mixins that give entities their view slot and types their size are not applied in a unit test. */
    private static final class Host extends LegacyMonsterHost implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
        private Object view;

        @SuppressWarnings({"unchecked", "rawtypes"})
        Host(Level level) {
            super((EntityType) EntityType.ZOMBIE, level, null);
        }

        @Override
        public void mcc$setSize(float width, float height) {}

        /** The game's own tick asks for configuration, which no unit test loads; who leaves on peaceful is decided around it. */
        @Override
        public void mcc$superTick() {}

        @Override
        public Object legacyconnector$slot1710() {
            return view;
        }

        @Override
        public void legacyconnector$setSlot1710(Object value) {
            view = value;
        }
    }

    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.living();
    }

    private static <T extends Entity> T in(Class<T> type, Difficulty difficulty) throws ReflectiveOperationException {
        BlocksLevel level = BlocksLevel.of(Map.of());
        var data = level.getLevelData();
        Allocated.set(level, Level.class, "levelData", Proxy.newProxyInstance(PeacefulMobs1710Test.class.getClassLoader(), new Class<?>[] {WritableLevelData.class},
                (p, m, a) -> m.getReturnType() == Difficulty.class ? difficulty : m.invoke(data, a)));
        assertTrue(level.getDifficulty() == difficulty);
        var host = new Host(level);
        T legacy = type.cast(LegacyHosts.construct(type, host, level));
        Allocated.set(host, LegacyMobHost.class, "legacy", legacy);
        org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge.bind(legacy, host);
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
