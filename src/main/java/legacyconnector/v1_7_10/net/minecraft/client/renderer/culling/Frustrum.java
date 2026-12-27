package legacyconnector.v1_7_10.net.minecraft.client.renderer.culling;

import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;

/**
 * The camera frustum: world boxes against the frustum the game draws the level with. The position set is not used: 1.7.10 subtracted it because its
 * planes were relative to the viewer, the modern frustum knows where its camera is.
 */
public class Frustrum implements ICamera {
    public double xPosition;
    public double yPosition;
    public double zPosition;

    @Override
    public void setPosition(double x, double y, double z) {
        this.xPosition = x;
        this.yPosition = y;
        this.zPosition = z;
    }

    @Override
    public boolean isBoundingBoxInFrustum(AxisAlignedBB box) {
        return isBoxInFrustum(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    public boolean isBoxInFrustum(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        double size = maxX - minX + (maxY - minY) + (maxZ - minZ);
        if (Double.isInfinite(size) || Double.isNaN(size)) return true; // TileEntity.INFINITE_EXTENT_AABB
        var renderer = net.minecraft.client.Minecraft.getInstance() == null ? null : net.minecraft.client.Minecraft.getInstance().levelRenderer;
        var frustum = renderer == null ? null : renderer.getFrustum();
        return frustum == null || frustum.isVisible(new net.minecraft.world.phys.AABB(minX, minY, minZ, maxX, maxY, maxZ));
    }
}
