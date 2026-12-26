package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelLeashKnot;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** 1.7.10's leash knot renderer: the knot model on the fence post. */
public class RenderLeashKnot extends Render {
    private static final ResourceLocation KNOT = new ResourceLocation("textures/entity/lead_knot.png");
    private final ModelLeashKnot leashKnotModel = new ModelLeashKnot();

    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.EntityLeashKnot knot, double x, double y, double z, float yaw, float partialTicks) {
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glScalef(-1.0F, -1.0F, 1.0F);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        bindEntityTexture(knot);
        leashKnotModel.render(knot, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F);
        GL11.glPopMatrix();
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLeashKnot knot) doRender(knot, x, y, z, yaw, partialTicks);
    }

    /** 1.7.10's typed overload, the one a mod's subclass overrides to give its mob its own skin. */
    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.EntityLeashKnot knot) {
        return KNOT;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLeashKnot knot ? getEntityTexture(knot) : KNOT;
    }
}
