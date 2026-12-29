package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.entity.effect.EntityLightningBolt;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 lightning renderer: four nested translucent bolts with two branches, their course drawn from the bolt's own seed. */
public class RenderLightningBolt extends Render<EntityLightningBolt> {
    public RenderLightningBolt(RenderManager renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public void doRender(EntityLightningBolt entity, double x, double y, double z, float entityYaw, float partialTicks) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        long seed = EntityLightningBolt.mcc$get$boltVertex(entity);
        double[] offX = new double[8];
        double[] offZ = new double[8];
        double atX = 0.0D;
        double atZ = 0.0D;
        Random random = new Random(seed);
        for (int i = 7; i >= 0; --i) {
            offX[i] = atX;
            offZ[i] = atZ;
            atX += (double) (random.nextInt(11) - 5);
            atZ += (double) (random.nextInt(11) - 5);
        }
        for (int shell = 0; shell < 4; ++shell) {
            Random random1 = new Random(seed);
            for (int branch = 0; branch < 3; ++branch) {
                int top = branch > 0 ? 7 - branch : 7;
                int bottom = branch > 0 ? top - 2 : 0;
                double dx = offX[top] - atX;
                double dz = offZ[top] - atZ;
                for (int i = top; i >= bottom; --i) {
                    double upperX = dx;
                    double upperZ = dz;
                    if (branch == 0) {
                        dx += (double) (random1.nextInt(11) - 5);
                        dz += (double) (random1.nextInt(11) - 5);
                    } else {
                        dx += (double) (random1.nextInt(31) - 15);
                        dz += (double) (random1.nextInt(31) - 15);
                    }
                    double upper = 0.1D + (double) shell * 0.2D;
                    if (branch == 0) upper *= (double) i * 0.1D + 1.0D;
                    double lower = 0.1D + (double) shell * 0.2D;
                    if (branch == 0) lower *= (double) (i - 1) * 0.1D + 1.0D;
                    buffer.begin(5, DefaultVertexFormats.POSITION_COLOR);
                    for (int corner = 0; corner < 5; ++corner) {
                        boolean east = corner == 1 || corner == 2;
                        boolean south = corner == 2 || corner == 3;
                        buffer.pos(x + 0.5D + (east ? lower : -lower) + dx, y + (double) (i * 16), z + 0.5D + (south ? lower : -lower) + dz)
                                .color(0.45F, 0.45F, 0.5F, 0.3F).endVertex();
                        buffer.pos(x + 0.5D + (east ? upper : -upper) + upperX, y + (double) ((i + 1) * 16), z + 0.5D + (south ? upper : -upper) + upperZ)
                                .color(0.45F, 0.45F, 0.5F, 0.3F).endVertex();
                    }
                    tessellator.draw();
                }
            }
        }
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLightningBolt entity) {
        return null;
    }
}
