package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * 1.7.10's lightning bolt renderer as mods subclass or instantiate it: the modern renderer of the entity's type draws the game's own bolts; a mod's own
 * bolt is drawn here as 1.7.10 did, four nested glows of a jagged trunk with two branches, all from the bolt's {@code boltVertex} seed.
 */
public class RenderLightningBolt extends Render {
    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.effect.EntityLightningBolt bolt, double x, double y, double z, float yaw, float partialTicks) {
        if (bolt.mcc$entity != null && !(bolt.mcc$entity instanceof org.kylebeep.legacyconnector.v1_7_10.entity.LegacyHost)) {
            RenderModernEntity.INSTANCE.doRender(bolt, x, y, z, yaw, partialTicks);
            return;
        }
        Tessellator tessellator = Tessellator.mcc$get$instance();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        double[] xs = new double[8];
        double[] zs = new double[8];
        double endX = 0.0D;
        double endZ = 0.0D;
        Random random = new Random(bolt.boltVertex);
        for (int i = 7; i >= 0; --i) {
            xs[i] = endX;
            zs[i] = endZ;
            endX += random.nextInt(11) - 5;
            endZ += random.nextInt(11) - 5;
        }
        for (int glow = 0; glow < 4; ++glow) {
            random = new Random(bolt.boltVertex);
            for (int branch = 0; branch < 3; ++branch) {
                int top = branch > 0 ? 7 - branch : 7;
                int bottom = branch > 0 ? top - 2 : 0;
                double bx = xs[top] - endX;
                double bz = zs[top] - endZ;
                int spread = branch == 0 ? 11 : 31;
                for (int i = top; i >= bottom; --i) {
                    double fromX = bx;
                    double fromZ = bz;
                    bx += random.nextInt(spread) - spread / 2;
                    bz += random.nextInt(spread) - spread / 2;
                    tessellator.startDrawing(GL11.GL_TRIANGLE_STRIP);
                    tessellator.setColorRGBA_F(0.45F, 0.45F, 0.5F, 0.3F);
                    double upper = 0.1D + glow * 0.2D;
                    double lower = upper;
                    if (branch == 0) {
                        upper *= i * 0.1D + 1.0D;
                        lower *= (i - 1) * 0.1D + 1.0D;
                    }
                    for (int corner = 0; corner < 5; ++corner) {
                        double ux = x + 0.5D - upper;
                        double uz = z + 0.5D - upper;
                        double lx = x + 0.5D - lower;
                        double lz = z + 0.5D - lower;
                        if (corner == 1 || corner == 2) {
                            ux += upper * 2.0D;
                            lx += lower * 2.0D;
                        }
                        if (corner == 2 || corner == 3) {
                            uz += upper * 2.0D;
                            lz += lower * 2.0D;
                        }
                        tessellator.addVertex(lx + bx, y + i * 16, lz + bz);
                        tessellator.addVertex(ux + fromX, y + (i + 1) * 16, uz + fromZ);
                    }
                    tessellator.draw();
                }
            }
        }
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.effect.EntityLightningBolt bolt) doRender(bolt, x, y, z, yaw, partialTicks);
        else RenderModernEntity.INSTANCE.doRender(entity, x, y, z, yaw, partialTicks);
    }

    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.effect.EntityLightningBolt bolt) {
        return null;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.effect.EntityLightningBolt bolt ? getEntityTexture(bolt) : null;
    }
}
