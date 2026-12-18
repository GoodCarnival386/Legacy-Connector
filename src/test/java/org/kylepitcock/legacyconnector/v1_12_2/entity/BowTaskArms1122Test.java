package org.kylepitcock.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.IRangedAttackMob;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIAttackRangedBow;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityMob;
import org.junit.jupiter.api.Test;

/** 1.12's bow task told its archer when it raised and lowered the bow (mods' models read the flag). */
class BowTaskArms1122Test {
    static final class Archer extends EntityMob implements IRangedAttackMob {
        final List<Boolean> arms = new ArrayList<>();

        Archer() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public void attackEntityWithRangedAttack(EntityLivingBase target, float distanceFactor) {
        }

        @Override
        public void setSwingingArms(boolean swingingArms) {
            arms.add(swingingArms);
        }
    }

    @Test
    void theArcherRaisesItsArmWhileTheTaskRuns() {
        Archer archer = new Archer();
        EntityAIAttackRangedBow task = new EntityAIAttackRangedBow(archer, 1.0D, 20, 15.0F);
        task.startExecuting();
        task.resetTask();
        assertEquals(List.of(true, false), archer.arms);
    }
}
