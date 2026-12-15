package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.Collection;
import java.util.function.Consumer;
import legacyconnector.v1_20_1.ForgeApi1201;
import legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistryWrapper;
import legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry;
import legacyconnector.v1_20_1.net.minecraftforge.registries.RegistryBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import org.kylepitcock.legacyconnector.v1_18_2.Buses1182;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge 36's own registries (forward stage A1): a mod made one in {@code RegistryEvent.NewRegistry} with {@code builder.create()}, which answered the
 * registry at once. NeoForge makes registries in {@code NewRegistryEvent}: during it the layer posts {@link NewRegistry1165} on the hosted mods'
 * buses and {@link #create} adds each builder to the running event.
 */
public final class Registry1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.16.5");
    private static volatile NewRegistryEvent current;

    private Registry1165() {}

    /** Hooks the event into the layer's mod bus; {@code modIds} are the hosted Forge mods. */
    public static void install(IEventBus layerBus, Collection<String> modIds) {
        // Forge 36 events NeoForge has no counterpart for, posted from NeoForge's (a listener registration does not initialize the event class)
        UseHoeEvent1165.install();
        TagsUpdated1165.install();
        layerBus.addListener((NewRegistryEvent e) -> {
            current = e;
            try {
                Buses1182.postEach(modIds, NewRegistry1165::new, "RegistryEvent.NewRegistry");
            } finally {
                current = null;
            }
        });
    }

    /** {@code RegistryBuilder.create()}: the registry, made in the running {@code NewRegistryEvent}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static IForgeRegistry create(RegistryBuilder builder) {
        NewRegistryEvent event = current;
        if (event != null) return (IForgeRegistry) ForgeApi1201.newRegistryCreate(event, builder).get();
        // outside the event (Forge 36 allowed it until the registries froze): made now, added when NeoForge's event comes
        ResourceKey key = ResourceKey.createRegistryKey(builder.mcc$name());
        Registry registry = builder.mcc$toNeo(key).create();
        ModContainer container = ModLoadingContext.get().getActiveContainer();
        IEventBus bus = container == null ? null : container.getEventBus();
        if (bus == null) LOG.warn("Legacy Connector: registry {} made outside a mod's construction is not added to the game", key.location());
        else bus.addListener(NewRegistryEvent.class, (Consumer<NewRegistryEvent>) e -> e.register(registry));
        return new ForgeRegistryWrapper(registry);
    }
}
