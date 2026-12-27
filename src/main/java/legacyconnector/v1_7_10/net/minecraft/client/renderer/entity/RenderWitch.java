package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** 1.7.10's witch renderer (also the base of mod witches): the witch model and texture, and the potion it holds to its nose. */
public class RenderWitch extends RenderLiving {
    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/witch.png");

    private final legacyconnector.v1_7_10.net.minecraft.client.model.ModelWitch witchModel;

    public RenderWitch() {
        super(new legacyconnector.v1_7_10.net.minecraft.client.model.ModelWitch(0.0F), 0.5F);
        this.witchModel = (legacyconnector.v1_7_10.net.minecraft.client.model.ModelWitch) mainModel;
    }

    /** 1.7.10's typed overload, the one a mod's subclass overrides to give its mob its own skin. */
    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityWitch witch) {
        return TEXTURE;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityWitch witch ? getEntityTexture(witch) : TEXTURE;
    }

    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityWitch witch, double x, double y, double z, float yaw, float partialTicks) {
        witchModel.field_82900_g = witch.getHeldItem() != null;
        super.doRender((legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving) witch, x, y, z, yaw, partialTicks);
    }

    @Override
    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityWitch witch) doRender(witch, x, y, z, yaw, partialTicks);
        else super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    /** What the witch holds hangs from its nose. */
    protected void renderEquippedItems(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityWitch witch, float partialTicks) {
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        super.renderEquippedItems(witch, partialTicks);
        var held = witch.getHeldItem();
        if (held == null || held.getItem() == null) return;
        var item = held.getItem();
        GL11.glPushMatrix();
        RenderBiped.mcc$childsHand(mainModel);
        witchModel.villagerNose.postRender(0.0625F);
        GL11.glTranslatef(-0.0625F, 0.53125F, 0.21875F);
        if (item instanceof legacyconnector.v1_7_10.net.minecraft.item.ItemBlock && legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks
                .renderItemIn3d(legacyconnector.v1_7_10.net.minecraft.block.Block.getBlockFromItem(item).getRenderType())) {
            GL11.glTranslatef(0.0F, 0.1875F, -0.3125F);
            GL11.glRotatef(20.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
            GL11.glScalef(0.375F, -0.375F, 0.375F);
        } else if (item == legacyconnector.v1_7_10.net.minecraft.init.Items.bow) {
            GL11.glTranslatef(0.0F, 0.125F, 0.3125F);
            GL11.glRotatef(-20.0F, 0.0F, 1.0F, 0.0F);
            GL11.glScalef(0.625F, -0.625F, 0.625F);
            GL11.glRotatef(-100.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
        } else if (item.isFull3D()) {
            if (item.shouldRotateAroundWhenRendering()) {
                GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
                GL11.glTranslatef(0.0F, -0.125F, 0.0F);
            }
            func_82410_b();
            GL11.glScalef(0.625F, -0.625F, 0.625F);
            GL11.glRotatef(-100.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
        } else {
            GL11.glTranslatef(0.25F, 0.1875F, -0.1875F);
            GL11.glScalef(0.375F, 0.375F, 0.375F);
            GL11.glRotatef(60.0F, 0.0F, 0.0F, 1.0F);
            GL11.glRotatef(-90.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(20.0F, 0.0F, 0.0F, 1.0F);
        }
        GL11.glRotatef(-15.0F, 1.0F, 0.0F, 0.0F);
        GL11.glRotatef(40.0F, 0.0F, 0.0F, 1.0F);
        var hand = (renderManager != null ? renderManager : RenderManager.instance).itemRenderer;
        hand.renderItem(witch, held, 0);
        if (item.requiresMultipleRenderPasses()) hand.renderItem(witch, held, 1);
        GL11.glPopMatrix();
    }

    @Override
    protected void renderEquippedItems(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityWitch witch) renderEquippedItems(witch, partialTicks);
        else super.renderEquippedItems(entity, partialTicks);
    }

    /** The grip of a tool or weapon. */
    protected void func_82410_b() {
        GL11.glTranslatef(0.0F, 0.1875F, 0.0F);
    }

    protected void preRenderCallback(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityWitch witch, float partialTicks) {
        GL11.glScalef(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    protected void preRenderCallback(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityWitch witch) preRenderCallback(witch, partialTicks);
        else super.preRenderCallback(entity, partialTicks);
    }
}
