package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers;

import com.mojang.authlib.GameProfile;
import legacyconnector.v1_12_2.net.minecraft.client.model.ModelRenderer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderItem;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntitySkullRenderer;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombieVillager;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityVillager;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemArmor;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTUtil;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import net.minecraft.core.UUIDUtil;

/** 1.12.2 head layer: a non-helmet item in the head slot (pumpkins, skulls, banners) on the head part, in the HEAD transform. */
public class LayerCustomHead implements LayerRenderer<EntityLivingBase> {
    private final ModelRenderer modelRenderer;

    public LayerCustomHead(ModelRenderer modelRendererIn) {
        this.modelRenderer = modelRendererIn;
    }

    @Override
    public void doRenderLayer(EntityLivingBase entitylivingbaseIn, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        ItemStack stack = entitylivingbaseIn.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
        if (stack.isEmpty()) return;
        if (stack.getItem() instanceof ItemArmor armor && armor.getEquipmentSlot() == EntityEquipmentSlot.HEAD) return;
        GlStateManager.pushMatrix();
        if (entitylivingbaseIn.isSneaking()) GlStateManager.translate(0.0F, 0.2F, 0.0F);
        if (entitylivingbaseIn.isChild()) {
            GlStateManager.translate(0.0F, 0.5F * scale, 0.0F);
            GlStateManager.scale(0.7F, 0.7F, 0.7F);
            GlStateManager.translate(0.0F, 16.0F * scale, 0.0F);
        }
        modelRenderer.postRender(0.0625F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        // a head is drawn as the block's model around the wearer's head: its item model, 0.625 small, sits inside that head
        if (stack.getItem() == Items.SKULL) {
            GlStateManager.scale(1.1875F, -1.1875F, -1.1875F);
            if (entitylivingbaseIn instanceof EntityVillager || entitylivingbaseIn instanceof EntityZombieVillager) GlStateManager.translate(0.0F, 0.0625F, 0.0F);
            TileEntitySkullRenderer.instance.renderSkull(-0.5F, 0.0F, -0.5F, EnumFacing.UP, 180.0F, stack.getMetadata(), mcc$owner(stack), -1, limbSwing);
            GlStateManager.popMatrix();
            return;
        }
        GlStateManager.translate(0.0F, -0.25F, 0.0F);
        GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.scale(0.625F, -0.625F, -0.625F);
        RenderItem.mcc$instance().renderItem(stack, entitylivingbaseIn, ItemCameraTransforms.TransformType.HEAD, false);
        GlStateManager.popMatrix();
    }

    private static GameProfile mcc$owner(ItemStack stack) {
        var tag = stack.getTagCompound();
        if (tag == null) return null;
        if (tag.hasKey("SkullOwner", 10)) return NBTUtil.readGameProfileFromNBT(tag.getCompoundTag("SkullOwner"));
        String name = tag.hasKey("SkullOwner", 8) ? tag.getString("SkullOwner") : "";
        return name.isBlank() ? null : new GameProfile(UUIDUtil.createOfflinePlayerUUID(name), name);
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
