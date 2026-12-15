package org.kylepitcock.legacyconnector.v1_18_2;

import java.util.Collection;
import java.util.function.Supplier;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Posts a Forge 1.18.2 mod-bus event the host never posts on the mod bus of each hosted mod, with that mod as the active container (its
 * {@code setRegistryName("name")} and resource lookups take its namespace), one mod at a time, as Forge did. A handler that throws is reported and
 * the next mod still gets the event.
 */
public final class Buses1182 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.18.2");

    private Buses1182() {}

    /** {@code event} makes a fresh event per mod (a handler may cancel or fill it). */
    public static void postEach(Collection<String> modIds, Supplier<? extends Event> event, String what) {
        ModLoadingContext context = ModLoadingContext.get();
        ModContainer before = context.getActiveContainer();
        try {
            for (String id : modIds) {
                ModContainer c = ModList.get().getModContainerById(id).orElse(null);
                if (c == null || c.getEventBus() == null) continue;
                try {
                    context.setActiveContainer(c);
                    c.getEventBus().post(event.get());
                } catch (VirtualMachineError fatal) {
                    throw fatal;
                } catch (RuntimeException | Error ex) {
                    // also plain errors (a mod's mixin accessor whose target is gone: IllegalClassLoadError; a registry assertion): one mod's
                    // handler must not stop the others'
                    LOG.warn("{} failed in its {} handler: {}", id, what, ex.toString());
                    org.kylepitcock.legacyconnector.v1_20_1.LoadGuard1201.recordContained(id, what, ex);
                }
            }
        } finally {
            context.setActiveContainer(before);
        }
    }
}
