package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Client members of 1.16.5 to 1.20.1 that 1.21.1 has in another form. */
public final class LateGapsClient1201 {
    private LateGapsClient1201() {
    }

    /** {@code RenderSystem.setupLevelDiffuseLighting(light0, light1, pose)}: 1.20.1 turned both lights by the matrix; 1.21.1 takes them already turned. */
    public static void setupLevelDiffuseLighting(Vector3f light0, Vector3f light1, Matrix4f pose) {
        RenderSystem.setupLevelDiffuseLighting(pose.transformDirection(light0, new Vector3f()), pose.transformDirection(light1, new Vector3f()));
    }

    /** {@code MultiPlayerGameMode.useItemOn(player, level, hand, hit)} of 1.18.2: the level is the player's since 1.19. */
    public static InteractionResult useItemOn(MultiPlayerGameMode mode, LocalPlayer player, ClientLevel level, InteractionHand hand, BlockHitResult hit) {
        return mode.useItemOn(player, hand, hit);
    }

    /** {@code RecipeBookComponent.updateScreenPosition(widthTooNarrow, width, imageWidth)}: the book keeps that flag from {@code init} itself now. */
    public static int updateScreenPosition(RecipeBookComponent book, boolean widthTooNarrow, int width, int imageWidth) {
        return book.updateScreenPosition(width, imageWidth);
    }
}
