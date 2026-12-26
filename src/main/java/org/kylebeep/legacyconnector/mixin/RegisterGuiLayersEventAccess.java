package org.kylebeep.legacyconnector.mixin;

import java.util.List;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.GuiLayerManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The layers collected so far, for {@link org.kylebeep.legacyconnector.v1_20_1.client.GuiLayerWrap}. */
@Mixin(value = RegisterGuiLayersEvent.class, remap = false)
public interface RegisterGuiLayersEventAccess {
    @Accessor("layers")
    List<GuiLayerManager.NamedLayer> legacyconnector$layers();
}
