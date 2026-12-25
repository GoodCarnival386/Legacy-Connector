package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

/** The client members of {@link Members1132}, apart so that a dedicated server never loads their types. */
public final class ClientMembers1132 {
    private ClientMembers1132() {}

    /** {@code minecraft.refreshResources()}: the reload runs on its own. */
    public static void reloadResources(Minecraft minecraft) {
        minecraft.reloadResourcePacks();
    }

    /** {@code playerController.processRightClickBlock(player, world, pos, side, hit, hand)}. */
    public static net.minecraft.world.InteractionResult rightClick(net.minecraft.client.multiplayer.MultiPlayerGameMode mode,
            net.minecraft.client.player.LocalPlayer player, net.minecraft.client.multiplayer.ClientLevel level, net.minecraft.core.BlockPos pos,
            net.minecraft.core.Direction side, net.minecraft.world.phys.Vec3 hit, net.minecraft.world.InteractionHand hand) {
        return mode.useItemOn(player, hand, new net.minecraft.world.phys.BlockHitResult(hit, side, pos, false));
    }

    /** {@code gui.drawTexturedModalRect(x, y, sprite, width, height)}. */
    public static void blit(Object gui, int x, int y, net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, int width, int height) {
        org.kylebeep.legacyconnector.v1_15_2.migrate.Gui1152.blit(x, y, 0, width, height, sprite);
    }

    /** {@code humanoidModel.copyModelAngles(from, to)}. */
    public static void copyAngles(Object model, ModelPart from, ModelPart to) {
        to.copyFrom(from);
    }

    /** {@code model.setModelAttributes(other)}: takes over the other model's swing, riding and age state. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void copyAttributes(EntityModel model, EntityModel other) {
        other.copyPropertiesTo(model);
    }
}
