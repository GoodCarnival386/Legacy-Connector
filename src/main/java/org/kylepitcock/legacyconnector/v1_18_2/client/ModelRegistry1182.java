package org.kylepitcock.legacyconnector.v1_18_2.client;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/**
 * Forge 1.18.2's {@code ModelRegistryEvent}, posted when the models start loading (with NeoForge's {@code ModelEvent.RegisterAdditional}, by
 * {@link Client1182}): mods add their extra models there ({@code ForgeModelBakery.addSpecialModel}) and register model loaders.
 */
public class ModelRegistry1182 extends Event implements IModBusEvent {
    public ModelRegistry1182() {}
}
