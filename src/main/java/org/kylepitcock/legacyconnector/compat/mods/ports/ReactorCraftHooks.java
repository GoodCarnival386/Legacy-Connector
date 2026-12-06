package org.kylepitcock.legacyconnector.compat.mods.ports;

/** MOD-SPECIFIC: runtime side of the ReactorCraft fixes ({@code loader/.../compat/ports/ReactorCraftFixes}). */
public final class ReactorCraftHooks {
    private ReactorCraftHooks() {}

    /** Tritium lamp: the age of a lit lamp; a lamp that was never lit (no creation time) does not age. */
    public static long lampAge(long now, long created) {
        return created == 0L ? 0L : now - created;
    }
}
