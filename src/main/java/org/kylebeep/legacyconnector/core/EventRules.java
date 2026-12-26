package org.kylebeep.legacyconnector.core;

/** Where Forge posted nothing, or took no cancel, although NeoForge's counterpart of the event does. */
public final class EventRules {
    private EventRules() {}

    /** A dead player's drops: EntityPlayerMP posted no drops event at all when the inventory was kept or the player only watched. */
    public static boolean postsDrops(boolean player, boolean keepInventory, boolean spectator) {
        return !player || !keepInventory && !spectator;
    }

    /** A handler that answered bone meal ALLOW: the server used one up. */
    public static boolean usesBonemeal(boolean allow, boolean clientSide) {
        return allow && !clientSide;
    }

    /** spawnEntity dropped a cancelled EntityJoinWorldEvent for players: they joined all the same. */
    public static boolean joinCancels(boolean canceled, boolean player) {
        return canceled && !player;
    }
}
