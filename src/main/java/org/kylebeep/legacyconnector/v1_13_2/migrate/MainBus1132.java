package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.Set;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime;
import org.kylebeep.legacyconnector.v1_20_1.LoadGuard1201;

/**
 * Events Forge 25 (1.13.2) posted on {@code MinecraftForge.EVENT_BUS} that belong to a mod's own bus since Forge 28 ({@code ModLoader.postEvent}), so that the
 * layer posts them there: the model registry (where mods registered their entity renderers), the stitching of an atlas, the block and item colours and the
 * baked models. Read from {@code ForgeHooksClient} and {@code ModLoader} of both. A 1.13.2 mod's listener on the main bus goes to its own bus; one of a newer
 * mod stays ignored, as its Forge never called it.
 */
public final class MainBus1132 {
    /** What the five are after translation, by name: they are client classes. */
    private static final Set<String> EVENTS = Set.of(
            "org.kylebeep.legacyconnector.v1_18_2.client.ModelRegistry1182",
            "org.kylebeep.legacyconnector.v1_18_2.client.TextureStitchPre1182",
            "net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent",
            "net.neoforged.neoforge.client.event.RegisterColorHandlersEvent",
            "net.neoforged.neoforge.client.event.RegisterColorHandlersEvent$Block",
            "net.neoforged.neoforge.client.event.RegisterColorHandlersEvent$Item",
            "net.neoforged.neoforge.client.event.ModelEvent$BakingCompleted",
            "net.neoforged.neoforge.client.event.ModelEvent$ModifyBakingResult");

    private MainBus1132() {}

    static boolean moved(String sourceVersion, String event) {
        return "1.13.2".equals(sourceVersion) && EVENTS.contains(event);
    }

    /** The bus a listener of {@code type}, which the mod that loads now puts on {@code bus}, has to sit on. */
    public static IEventBus busOf(IEventBus bus, Class<?> type) {
        if (bus != NeoForge.EVENT_BUS || type == null || !IModBusEvent.class.isAssignableFrom(type)) return bus;
        String mod = LoadGuard1201.activeMod();
        if (mod == null || !moved(Forge1201Runtime.sourceVersion(mod), type.getName())) return bus;
        IEventBus own = legacyconnector.v1_20_1.net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.activeContainer(ModLoadingContext.get()).getEventBus();
        return own == null ? bus : own;
    }
}
