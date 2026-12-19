package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.client.DeltaTracker;

/**
 * Client helpers of {@code mixin-targets.tsv} ({@code rewrap} flags of client targets): kept out of {@link MixinTargetCompat}, which dedicated servers
 * load, because a helper that makes a client type would fail that class there.
 */
public final class MixinTargetClientCompat {
    private MixinTargetClientCompat() {}

    /**
     * The tracker carrying a partial tick a mixin replaced ({@code rewrap} rows): 1.16-1.20 passed the frame's partial tick as one {@code float} that
     * every later use got, 1.21.1 passes the tracker on. The tracker itself while the value is unchanged; otherwise one whose partial tick is the
     * replaced value (either kind, as the old parameter was the only one) and whose tick deltas are the frame's (old screens got the delta, not the
     * partial tick).
     */
    public static DeltaTracker withPartialTick(DeltaTracker tracker, float partialTick) {
        if (Float.floatToIntBits(partialTick) == Float.floatToIntBits(MixinTargetCompat.partialTick(tracker))) return tracker;
        return new DeltaTracker() {
            @Override
            public float getGameTimeDeltaTicks() {
                return tracker.getGameTimeDeltaTicks();
            }

            @Override
            public float getGameTimeDeltaPartialTick(boolean runsNormally) {
                return partialTick;
            }

            @Override
            public float getRealtimeDeltaTicks() {
                return tracker.getRealtimeDeltaTicks();
            }
        };
    }

    /** 1.20.1 {@code ClientLevel.addPlayer(id, player)} is 1.21.1's {@code addEntity(entity)} for a player: its handlers run for players only. */
    public static boolean isClientPlayer(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.client.player.AbstractClientPlayer;
    }

    public static net.minecraft.client.player.AbstractClientPlayer clientPlayerOf(net.minecraft.world.entity.Entity entity) {
        return (net.minecraft.client.player.AbstractClientPlayer) entity;
    }

    /**
     * {@code this=} helper of the C rows that moved 1.19.2 {@code ItemRenderer}'s GUI item methods to {@code GuiGraphics}: a handler that took the mixin
     * for the item renderer gets the game's, and the graphics object becomes the one its 1.19.2 item calls draw with ({@code Gui1192.pose}).
     */
    /**
     * {@code this=} helper of the C row that moved Forge 1.19.2 {@code Screen.renderTooltipInternal} to {@code GuiGraphics}: a handler that took the mixin
     * for the screen gets the screen being drawn (1.19.2 drew a screen's tooltip from its own render; null outside a screen, as no screen drew then).
     */
    public static net.minecraft.client.gui.screens.Screen screenOf(Object graphics) {
        return net.minecraft.client.Minecraft.getInstance().screen;
    }

    public static net.minecraft.client.renderer.entity.ItemRenderer itemRendererOf(Object graphics) {
        if (graphics instanceof net.minecraft.client.gui.GuiGraphics g) org.kylepitcock.legacyconnector.v1_19_2.migrate.Gui1192.pose(g);
        return net.minecraft.client.Minecraft.getInstance().getItemRenderer();
    }

    /**
     * 1.19.2 {@code ItemRenderer.renderGuiItem(stack, x, y, model)} took the item's model; 1.21.1 {@code GuiGraphics.renderItem} looks it up itself from
     * its entity, level and seed. The handler gets the model for the client player and level, which differs only for items whose model overrides read
     * the holder.
     */
    public static net.minecraft.client.resources.model.BakedModel guiModelOf(net.minecraft.world.item.ItemStack stack) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        return mc.getItemRenderer().getModel(stack, mc.level, mc.player, 0);
    }

    /**
     * The {@code PoseStack} parameter of a 1.19.2 screen method that 1.20 moved to {@code GuiGraphics} (argmap token {@code @this}): the graphics
     * object's stack, which also becomes the one the handler's 1.19.2 drawing calls draw with ({@code Gui1192.pose}).
     */
    public static com.mojang.blaze3d.vertex.PoseStack graphicsPose(Object graphics) {
        return org.kylepitcock.legacyconnector.v1_19_2.migrate.Gui1192.pose((net.minecraft.client.gui.GuiGraphics) graphics);
    }
}
