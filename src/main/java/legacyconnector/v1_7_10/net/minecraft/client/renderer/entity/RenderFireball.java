package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * 1.7.10's fireball renderer (ghast and blaze fireballs, mod fireballs registered with it): the fire charge icon as one flat face turned to the
 * viewer, {@code scale} blocks wide (2.0 large, 0.5 small). Its full light is the entity's own answer ({@code getBrightnessForRender}).
 */
public class RenderFireball extends Render {
    private final float scale;

    public RenderFireball(float scale) {
        this.scale = scale;
    }

    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityFireball fireball, double x, double y, double z, float yaw, float partialTicks) {
        IIcon icon = legacyconnector.v1_7_10.net.minecraft.init.Items.fire_charge.getIconFromDamage(0);
        if (icon == null) return;
        GL11.glPushMatrix();
        bindEntityTexture(fireball);
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glEnable(0x803A); // GL_RESCALE_NORMAL
        GL11.glScalef(scale, scale, scale);
        RenderSnowball.mcc$face(this, Tessellator.mcc$get$instance(), icon);
        GL11.glDisable(0x803A);
        GL11.glPopMatrix();
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityFireball fireball) doRender(fireball, x, y, z, yaw, partialTicks);
    }

    /** 1.7.10's typed overload, the one a mod's subclass overrides to give its mob its own skin. */
    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityFireball fireball) {
        return TextureMap.locationItemsTexture;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityFireball fireball ? getEntityTexture(fireball) : TextureMap.locationItemsTexture;
    }
}
