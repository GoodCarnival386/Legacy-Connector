package legacyconnector.v1_12_2.net.minecraft.client.model;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityShulker;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** 1.12.2 shulker model: base, lid and head (64x64 texture). The lid rises and turns as far as the shulker peeks out. */
public class ModelShulker extends ModelBase {
    public final ModelRenderer base;
    public final ModelRenderer lid;
    public ModelRenderer head;

    public ModelShulker() {
        textureHeight = 64;
        textureWidth = 64;
        lid = new ModelRenderer(this);
        base = new ModelRenderer(this);
        head = new ModelRenderer(this);
        lid.setTextureOffset(0, 0).addBox(-8.0F, -16.0F, -8.0F, 16, 12, 16);
        lid.setRotationPoint(0.0F, 24.0F, 0.0F);
        base.setTextureOffset(0, 28).addBox(-8.0F, -8.0F, -8.0F, 16, 8, 16);
        base.setRotationPoint(0.0F, 24.0F, 0.0F);
        head.setTextureOffset(0, 52).addBox(-3.0F, 0.0F, -3.0F, 6, 6, 6);
        head.setRotationPoint(0.0F, 12.0F, 0.0F);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn) {
        float partial = ageInTicks - Entity.mcc$get$ticksExisted(entityIn);
        float peek = entityIn instanceof EntityShulker shulker ? shulker.getClientPeekAmount(partial) : 0.0F;
        float turn = (0.5F + peek) * (float) Math.PI;
        float open = -1.0F + MathHelper.sin(turn);
        float bob = turn > (float) Math.PI ? MathHelper.sin(ageInTicks * 0.1F) * 0.7F : 0.0F;
        lid.setRotationPoint(0.0F, 16.0F + MathHelper.sin(turn) * 8.0F + bob, 0.0F);
        lid.rotateAngleY = peek > 0.3F ? open * open * open * open * (float) Math.PI * 0.125F : 0.0F;
        head.rotateAngleX = headPitch * 0.017453292F;
        head.rotateAngleY = netHeadYaw * 0.017453292F;
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        base.render(scale);
        lid.render(scale);
    }
}
