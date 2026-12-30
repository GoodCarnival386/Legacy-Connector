package org.kylebeep.legacyconnector.core;

import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;

/** An expiring item an old handler kept by cancelling Forge's event. */
public final class ItemExpiry {
    private ItemExpiry() {}

    /**
     * Old Forge kept a cancelled item whatever extra life it was given, and asked again on the next tick if that was none. The game removes an item whose
     * age still reaches its life, so it gets at least what lets it live one tick.
     */
    public static void keep(ItemExpireEvent event, int extraLife) {
        var item = event.getEntity();
        event.addExtraLife(needed(extraLife, item.getAge(), item.lifespan, event.getExtraLife()));
    }

    static int needed(int extraLife, int age, int lifespan, int given) {
        return Math.max(extraLife, age - lifespan - given + 1);
    }
}
