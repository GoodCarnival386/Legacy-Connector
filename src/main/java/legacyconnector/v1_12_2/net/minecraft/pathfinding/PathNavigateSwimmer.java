package legacyconnector.v1_12_2.net.minecraft.pathfinding;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mob navigation over the modern navigation of the mob (the host's navigation does the moving). */
public class PathNavigateSwimmer extends PathNavigate {
    public PathNavigateSwimmer(EntityLiving entity, World world) {
        super(entity, world);
    }

    @Override
    protected PathFinder getPathFinder() {
        nodeProcessor = new SwimNodeProcessor();
        return new PathFinder(nodeProcessor);
    }

    @Override
    protected boolean canNavigate() {
        return isInLiquid();
    }

    /** The middle of the mob. */
    @Override
    protected Vec3d getEntityPosition() {
        return new Vec3d(entity.mcc$x(), entity.mcc$y() + Entity.mcc$get$height(entity) * 0.5D, entity.mcc$z());
    }

    /** Takes the farthest of the next six points that it sees within six blocks. */
    @Override
    protected void pathFollow() {
        Path path = getPath();
        if (path == null) return;
        Vec3d at = getEntityPosition();
        float width = Entity.mcc$get$width(entity);
        if (at.squareDistanceTo(path.getVectorFromIndex(entity, path.getCurrentPathIndex())) < width * width) path.incrementPathIndex();
        for (int i = Math.min(path.getCurrentPathIndex() + 6, path.getCurrentPathLength() - 1); i > path.getCurrentPathIndex(); i--) {
            Vec3d point = path.getVectorFromIndex(entity, i);
            if (point.squareDistanceTo(at) > 36.0D || !isDirectPathBetweenPoints(at, point, 0, 0, 0)) continue;
            path.setCurrentPathIndex(i);
            break;
        }
        checkForStuck(at);
    }

    @Override
    protected boolean isDirectPathBetweenPoints(Vec3d from, Vec3d to, int sizeX, int sizeY, int sizeZ) {
        var hit = Entity.mcc$get$world(entity).rayTraceBlocks(from, new Vec3d(to.x, to.y + Entity.mcc$get$height(entity) * 0.5D, to.z), false, true, false);
        return hit == null || hit.typeOfHit == legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult.Type.MISS;
    }

    @Override
    public boolean canEntityStandOnPos(BlockPos pos) {
        return !Entity.mcc$get$world(entity).getBlockState(pos).isFullBlock();
    }
}
