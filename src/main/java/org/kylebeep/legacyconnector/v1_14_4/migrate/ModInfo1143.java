package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import net.neoforged.fml.loading.moddiscovery.NightConfigWrapper;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforgespi.language.IModInfo;

/** Mod metadata of Forge 25 to 28. No game class may be named here: mods read it from their mixin config plugins, before any may load. */
public final class ModInfo1143 {
    private ModInfo1143() {}

    /** {@code modInfo.getModConfig()}: the mod's own table of its file, empty when the loader keeps it in another form. */
    public static UnmodifiableConfig modConfig(IModInfo info) {
        if (info.getConfig() instanceof NightConfigWrapper wrapper) {
            UnmodifiableConfig config = ObfuscationReflectionHelper.getPrivateValue(NightConfigWrapper.class, wrapper, "config");
            if (config != null) return config;
        }
        Config own = Config.inMemory();
        own.set("modId", info.getModId());
        return own;
    }
}
