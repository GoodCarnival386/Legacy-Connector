package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import net.neoforged.fml.ModList;

/**
 * JEI 4 (1.12.2) plugins on EMI. With the real JEI the plugins run there ({@code compat.jei.Jei1122Bridge}) and EMI shows what JEI got; with EMI
 * alone, or JEI's API only emulated on EMI, EMI runs them ({@link Emi1122Host}).
 */
@EmiEntrypoint
public final class Emi1122Plugin implements EmiPlugin {
    private static Emi1122Host host;

    @Override
    public void register(EmiRegistry registry) {
        var mods = ModList.get();
        if (mods == null || !org.kylebeep.legacyconnector.compat.jei.Jei1122Host.onEmi(mods::isLoaded)) return;
        if (host == null) host = new Emi1122Host();
        host.register(registry);
    }
}
