package org.kylepitcock.legacyconnector.v1_13_2.migrate;

import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ReloadListeners1201;

/** Client-only half of {@link World1132}. */
public final class ClientWorld1132 {
    private ClientWorld1132() {}

    static void addEntity(Level level, Entity entity) {
        if (level instanceof ClientLevel client) client.addEntity(entity);
    }

    static Iterable<Entity> entities(Level level) {
        return level instanceof ClientLevel client ? client.entitiesForRendering() : java.util.List.of();
    }

    /** {@code blockColors.getColor(state, world, pos, tintIndex)}: every level the game hands out has the tint view 1.14 asks for. */
    public static int blockColor(BlockColors colors, BlockState state, LevelReader level, BlockPos pos, int tintIndex) {
        return colors.getColor(state, level instanceof BlockAndTintGetter tints ? tints : null, pos, tintIndex);
    }

    /** {@code resourceManager.addReloadListener(listener)}: 1.13 also ran the listener at once; before the first reload there is nothing to read yet. */
    public static void addReloadListener(ReloadableResourceManager manager, ResourceManagerReloadListener listener) {
        ReloadListeners1201.register(manager, listener);
        if (!manager.getNamespaces().isEmpty()) listener.onResourceManagerReload(manager);
    }

    /** {@code levelRenderer.drawSelectionBox(player, hit, pass, partialTicks)}. */
    public static void renderHitOutline(net.minecraft.client.renderer.LevelRenderer renderer, net.minecraft.world.entity.player.Player player,
                                        net.minecraft.world.phys.HitResult hit, int pass, float partialTicks) {
        org.kylepitcock.legacyconnector.v1_14_4.migrate.ClientLeftovers1144.renderHitOutline(renderer, net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera(),
                hit, pass);
    }
}
