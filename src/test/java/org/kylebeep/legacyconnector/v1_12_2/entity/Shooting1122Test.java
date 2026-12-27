package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.IRangedAttackMob;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIAttackRanged;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntitySenses;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.PathNavigate;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.PathNavigateGround;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2's shooting task: walks up until it has seen its target for twenty ticks, and draws the longer the further off that is. */
class Shooting1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    static final class Steps extends PathNavigateGround {
        int walks;
        int stops;

        private Steps() {
            super(null, null);
        }

        @Override
        public boolean tryMoveToEntityLiving(Entity target, double speed) {
            walks++;
            return true;
        }

        @Override
        public void clearPath() {
            stops++;
        }

        @Override
        public boolean noPath() {
            return true;
        }
    }

    public static class Archer extends EntityCreature implements IRangedAttackMob {
        Steps steps;
        EntityLivingBase target;
        List<Float> shots;
        boolean blind;

        public Archer(World world) {
            super(world);
        }

        @Override
        public PathNavigate getNavigator() {
            return steps != null ? steps : super.getNavigator();
        }

        @Override
        public EntityLivingBase getAttackTarget() {
            return target;
        }

        @Override
        public EntitySenses getEntitySenses() {
            return new EntitySenses(this) {
                @Override
                public boolean canSee(Entity seen) {
                    return !blind;
                }
            };
        }

        @Override
        public void attackEntityWithRangedAttack(EntityLivingBase at, float distanceFactor) {
            shots.add(distanceFactor);
        }

        @Override
        public void setSwingingArms(boolean swingingArms) {}
    }

    @Test
    void itWalksForASecondOfSightAndThenShoots() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of());
        var archer = HostedMob1122.in(Archer.class, level);
        var prey = HostedMob1122.in(Archer.class, level);
        archer.setPosition(0.5D, 64.0D, 0.5D);
        prey.setPosition(5.5D, 64.0D, 0.5D);
        archer.shots = new ArrayList<>();
        archer.steps = Allocated.of(Steps.class);
        var task = new EntityAIAttackRanged(archer, 1.0D, 20, 60, 10.0F);
        assertEquals(3, task.getMutexBits());
        assertFalse(task.shouldExecute(), "no target");
        archer.target = prey;
        assertTrue(task.shouldExecute());
        for (int i = 0; i < 40; i++) task.updateTask();
        assertEquals(19, archer.steps.walks);
        assertEquals(21, archer.steps.stops);
        assertEquals(List.of(), archer.shots);
        task.updateTask();
        assertEquals(List.of(0.5F), archer.shots, "half the range away: half way between 20 and 60 ticks");
        archer.blind = true;
        for (int i = 0; i < 41; i++) task.updateTask();
        assertEquals(1, archer.shots.size(), "out of sight");
        assertTrue(task.shouldContinueExecuting());
        archer.target = null;
        assertFalse(task.shouldContinueExecuting());
    }
}
