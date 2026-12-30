package org.kylebeep.legacyconnector.compat.jade;

import java.util.function.Function;
import legacyconnector.v1_12_2.mcp.mobius.waila.api.impl.ConfigHandler;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderWorldLastEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import snownee.jade.api.BlockAccessor;

/** Waila drew its block decorators in {@code RenderWorldLastEvent}, whether or not its tooltip's own screen drawing ran. */
public final class LegacyDecorators1122 {
    private final Function<BlockHitResult, BlockAccessor> accessor;
    private BlockHitResult target;

    LegacyDecorators1122(Function<BlockHitResult, BlockAccessor> accessor) {
        this.accessor = accessor;
        org.kylebeep.legacyconnector.core.WorldStateReset.onClientLogout(() -> target = null);
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        // Waila's ray trace stood still while its "show" setting was off
        if (ConfigHandler.instance().showTooltip()) {
            target = mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit : null;
        }
        if (target != null) LegacyJade1122.decorate(accessor.apply(target));
    }
}
