package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;
import legacyconnector.v1_12_2.net.minecraft.village.Village;
import legacyconnector.v1_12_2.net.minecraft.village.VillageDoorInfo;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Goes inside through a door of the village at night and in the rain. */
public class EntityAIMoveIndoors extends EntityAIBase {
    private final EntityCreature entity;
    private VillageDoorInfo doorInfo;
    private int insidePosX = -1;
    private int insidePosZ = -1;

    public EntityAIMoveIndoors(EntityCreature creature) {
        entity = creature;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        World world = EntityCreature.mcc$get$world(entity);
        if (world == null) return false;
        BlockPos pos = new BlockPos(entity);
        if (world.isDaytime() && (!world.isRaining() || world.getBiome(pos).canRain())) return false;
        if (!World.mcc$get$provider(world).hasSkyLight()) return false;
        if (entity.getRNG().nextInt(50) != 0) return false;
        if (insidePosX != -1 && entity.getDistanceSq(insidePosX, EntityCreature.mcc$get$posY(entity), insidePosZ) < 4.0D) return false;
        Village village = world.getVillageCollection().getNearestVillage(pos, 14);
        if (village == null) return false;
        doorInfo = village.getDoorInfo(pos);
        return doorInfo != null;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return !entity.getNavigator().noPath();
    }

    @Override
    public void startExecuting() {
        insidePosX = -1;
        BlockPos inside = doorInfo.getInsideBlockPos();
        double x = inside.getX() + 0.5D, y = inside.getY(), z = inside.getZ() + 0.5D;
        if (entity.getDistanceSq(inside) > 256.0D) {
            Vec3d way = RandomPositionGenerator.findRandomTargetBlockTowards(entity, 14, 3, new Vec3d(x, y, z));
            if (way != null) entity.getNavigator().tryMoveToXYZ(way.x, way.y, way.z, 1.0D);
        } else {
            entity.getNavigator().tryMoveToXYZ(x, y, z, 1.0D);
        }
    }

    @Override
    public void resetTask() {
        insidePosX = doorInfo.getInsideBlockPos().getX();
        insidePosZ = doorInfo.getInsideBlockPos().getZ();
        doorInfo = null;
    }
}
