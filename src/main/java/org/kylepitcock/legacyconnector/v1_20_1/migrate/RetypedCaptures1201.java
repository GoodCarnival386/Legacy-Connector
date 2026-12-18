package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * Values a 1.20.1 mixin handler captured from its target's parameters, where 1.21.1 passes them in another form (the loader's {@code InjectionRepair}
 * converts them back on entry to the handler).
 */
public final class RetypedCaptures1201 {
    private RetypedCaptures1201() {}

    /** A skull owner: 1.20.1 passed the {@code GameProfile} (null for none), 1.21.1 a {@code ResolvableProfile} holding it. */
    public static GameProfile gameProfile(ResolvableProfile profile) {
        return profile == null ? null : profile.gameProfile();
    }
}
