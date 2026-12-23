package org.kylebeep.legacyconnector;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;

/** Starts the game's registries for a unit test. Without the list of mods the first test of a run fails, and with it every later one that needs a block. */
public final class GameForTests {
    private GameForTests() {}

    public static void boot() {
        try {
            var dist = FMLLoader.class.getDeclaredField("dist");
            dist.setAccessible(true);
            dist.set(null, Dist.CLIENT);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** Gives the game's empty fluid type a value, which every new entity asks for: NeoForge registers it with its mod, which no unit test loads. */
    public static void entities() {
        try {
            var holder = net.neoforged.neoforge.registries.DeferredHolder.class.getDeclaredField("holder");
            holder.setAccessible(true);
            var empty = net.neoforged.neoforge.common.NeoForgeMod.EMPTY_TYPE;
            if (holder.get(empty) == null) {
                holder.set(empty, net.minecraft.core.Holder.direct(new net.neoforged.neoforge.fluids.FluidType(net.neoforged.neoforge.fluids.FluidType.Properties.create())));
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
