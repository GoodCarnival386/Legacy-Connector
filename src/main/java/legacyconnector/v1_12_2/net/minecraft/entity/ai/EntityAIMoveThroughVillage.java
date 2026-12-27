package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.Path;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.PathNavigateGround;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;
import legacyconnector.v1_12_2.net.minecraft.village.Village;
import legacyconnector.v1_12_2.net.minecraft.village.VillageDoorInfo;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Walks from door to door of the village the mob is in (zombies at any time, golems at night). */
public class EntityAIMoveThroughVillage extends EntityAIBase {
    private final EntityCreature entity;
    private final double movementSpeed;
    private Path path;
    private VillageDoorInfo doorInfo;
    private final boolean isNocturnal;
    /** The doors visited last, up to 16. */
    private final List<VillageDoorInfo> doorList = new ArrayList<>();

    public EntityAIMoveThroughVillage(EntityCreature creature, double speed, boolean onlyAtNight) {
        this.entity = creature;
        this.movementSpeed = speed;
        this.isNocturnal = onlyAtNight;
        setMutexBits(1);
        if (!(creature.getNavigator() instanceof PathNavigateGround)) throw new IllegalArgumentException("Unsupported mob for MoveThroughVillageGoal");
    }

    @Override
    public boolean shouldExecute() {
        if (doorList.size() > 15) doorList.remove(0);
        World world = Entity.mcc$get$world(entity);
        if (world == null || isNocturnal && world.isDaytime()) return false;
        Village village = world.getVillageCollection().getNearestVillage(new BlockPos(entity), 0);
        if (village == null) return false;
        doorInfo = findNearestDoor(village);
        if (doorInfo == null) return false;
        PathNavigateGround navigator = (PathNavigateGround) entity.getNavigator();
        BlockPos door = doorInfo.getDoorBlockPos();
        boolean enters = navigator.getEnterDoors();
        navigator.setBreakDoors(false);
        path = navigator.getPathToPos(door);
        navigator.setBreakDoors(enters);
        if (path != null) return true;
        Vec3d way = RandomPositionGenerator.findRandomTargetBlockTowards(entity, 10, 7, new Vec3d(door.getX(), door.getY(), door.getZ()));
        if (way == null) return false;
        navigator.setBreakDoors(false);
        path = navigator.getPathToXYZ(way.x, way.y, way.z);
        navigator.setBreakDoors(enters);
        return path != null;
    }

    @Override
    public boolean shouldContinueExecuting() {
        if (entity.getNavigator().noPath()) return false;
        float reach = Entity.mcc$get$width(entity) + 4.0F;
        return entity.getDistanceSq(doorInfo.getDoorBlockPos()) > (double) (reach * reach);
    }

    @Override
    public void startExecuting() {
        entity.getNavigator().setPath(path, movementSpeed);
    }

    @Override
    public void resetTask() {
        if (entity.getNavigator().noPath() || entity.getDistanceSq(doorInfo.getDoorBlockPos()) < 16.0D) doorList.add(doorInfo);
    }

    /** The nearest door that was not visited lately. */
    private VillageDoorInfo findNearestDoor(Village village) {
        VillageDoorInfo nearest = null;
        int best = Integer.MAX_VALUE;
        int x = MathHelper.floor(entity.mcc$x()), y = MathHelper.floor(entity.mcc$y()), z = MathHelper.floor(entity.mcc$z());
        for (VillageDoorInfo door : village.getVillageDoorInfoList()) {
            int distance = door.getDistanceSquared(x, y, z);
            if (distance >= best || doorList.stream().anyMatch(seen -> seen.getDoorBlockPos().equals(door.getDoorBlockPos()))) continue;
            nearest = door;
            best = distance;
        }
        return nearest;
    }
}
