package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.PathNavigateGround;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.village.Village;
import legacyconnector.v1_12_2.net.minecraft.village.VillageDoorInfo;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Keeps a creature that stands inside a door of the village at night from going out through doors. */
public class EntityAIRestrictOpenDoor extends EntityAIBase {
    private final EntityCreature entity;
    private VillageDoorInfo frontDoor;

    public EntityAIRestrictOpenDoor(EntityCreature creature) {
        entity = creature;
        if (!(creature.getNavigator() instanceof PathNavigateGround)) throw new IllegalArgumentException("Unsupported mob type for RestrictOpenDoorGoal");
    }

    @Override
    public boolean shouldExecute() {
        World world = EntityCreature.mcc$get$world(entity);
        if (world == null || world.isDaytime()) return false;
        BlockPos pos = new BlockPos(entity);
        Village village = world.getVillageCollection().getNearestVillage(pos, 16);
        if (village == null) return false;
        frontDoor = village.getNearestDoor(pos);
        return frontDoor != null && frontDoor.getDistanceToInsideBlockSq(pos) < 2.25D;
    }

    @Override
    public boolean shouldContinueExecuting() {
        if (EntityCreature.mcc$get$world(entity).isDaytime()) return false;
        return !frontDoor.getIsDetachedFromVillageFlag() && frontDoor.isInsideSide(new BlockPos(entity));
    }

    @Override
    public void startExecuting() {
        doors(false);
    }

    @Override
    public void resetTask() {
        doors(true);
        frontDoor = null;
    }

    private void doors(boolean use) {
        if (!(entity.getNavigator() instanceof PathNavigateGround ground)) return;
        ground.setBreakDoors(use);
        ground.setEnterDoors(use);
    }

    @Override
    public void updateTask() {
        frontDoor.incrementDoorOpeningRestrictionCounter();
    }
}
