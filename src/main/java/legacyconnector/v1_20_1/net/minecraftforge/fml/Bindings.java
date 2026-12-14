package legacyconnector.v1_20_1.net.minecraftforge.fml;

import java.util.function.Supplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Forge's {@code net.minecraftforge.fml.Bindings} (1.19.2 and 1.20.1): FML's handles on Forge services, which NeoForge dropped. Mods read the game event bus
 * through it ({@code Bindings.getForgeBus().get()}). The config handle is left out: NeoForge has no equivalent.
 */
public final class Bindings {
    private Bindings() {
    }

    /** The game event bus, as Forge's {@code MinecraftForge.EVENT_BUS}. */
    public static Supplier<IEventBus> getForgeBus() {
        return () -> NeoForge.EVENT_BUS;
    }
}
