package legacyconnector.v1_12_2.net.minecraft.entity.ai;

/** Swims up in water and lava (the modern float goal, for as long as the old game saw the mob in the water). */
public class EntityAISwimming extends GoalTask1122 {
    public EntityAISwimming(legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving entity) {
        super(entity, 4, org.kylebeep.legacyconnector.core.LegacyFloatGoal::new);
        if (entity.getNavigator() != null) entity.getNavigator().setCanSwim(true);
    }

}
