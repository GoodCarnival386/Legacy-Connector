package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;

/** The zombie's melee attack: its arms go up for the second half of the time between two hits. */
public class EntityAIZombieAttack extends EntityAIAttackMelee {
    private final EntityZombie zombie;
    private int raiseArmTicks;

    /** For mobs that are no zombie (not 1.12's own): the attack alone. */
    public EntityAIZombieAttack(EntityCreature zombie, double speedIn, boolean longMemoryIn) {
        super(zombie, speedIn, longMemoryIn);
        this.zombie = zombie instanceof EntityZombie z ? z : null;
    }

    public EntityAIZombieAttack(EntityZombie zombie, double speedIn, boolean longMemoryIn) {
        super(zombie, speedIn, longMemoryIn);
        this.zombie = zombie;
    }

    @Override
    public void startExecuting() {
        super.startExecuting();
        raiseArmTicks = 0;
    }

    @Override
    public void resetTask() {
        super.resetTask();
        if (zombie != null) zombie.setArmsRaised(false);
    }

    @Override
    public void updateTask() {
        super.updateTask();
        ++raiseArmTicks;
        if (zombie != null) zombie.setArmsRaised(raiseArmTicks >= 5 && attackTick < 10);
    }
}
