package org.kylepitcock.legacyconnector.compat.mods.ports;

import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;

/** MOD-SPECIFIC: runtime side of the Thermal Dynamics fixes ({@code loader/.../compat/ports/ThermalDynamicsFixes}). */
public final class ThermalDynamicsHooks {
    private ThermalDynamicsHooks() {}

    /** EntityTransport: the position just read, or none when the save had no position. */
    public static Object transportPos(NBTTagCompound tag, Object read) {
        return tag.hasKey("posx") ? read : null;
    }

    /** FilterLogic: the saved flag byte, or the filter's current (default) flags when the save had none. */
    public static byte filterFlags(NBTTagCompound tag, String key, Object filter) {
        if (tag.hasKey(key)) return tag.getByte(key);
        boolean[] flags = (boolean[]) Reflect.get(filter, "flags");
        int b = 0;
        for (int i = 0; i < flags.length && i < 8; i++) if (flags[i]) b |= 1 << i;
        return (byte) b;
    }
}
