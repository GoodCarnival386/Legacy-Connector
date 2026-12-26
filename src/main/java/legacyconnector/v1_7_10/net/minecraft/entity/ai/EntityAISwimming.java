package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import org.kylebeep.legacyconnector.core.LegacyFloatGoal;

public class EntityAISwimming extends GoalTask {
    public EntityAISwimming(EntityLiving entity) {
        super(entity, 4, LegacyFloatGoal::new);
        if (entity.getNavigator() != null) entity.getNavigator().setCanSwim(true);
    }
}
