package org.kylepitcock.legacyconnector.core;

/**
 * The client's block prediction sequence, for digging packets legacy code sends (no legacy version had sequences). The server sets its
 * acknowledgement to the sequence of each digging packet it handles, not to the highest one: a legacy packet sent with 0 right after a
 * predicted break reset it, the client never saw that break acknowledged and went on ignoring the server's later changes at those blocks
 * (a block put back stayed invisible). Every prediction the client started has sent its own packet before a legacy one, so a legacy
 * packet carries the latest sequence (#311).
 */
public final class ClientPrediction {
    private ClientPrediction() {}

    /** The sequence of the client's latest block prediction; 0 before any, or off the client. */
    public static int sequence() {
        return net.neoforged.fml.loading.FMLEnvironment.dist.isClient() ? Client.sequence() : 0;
    }

    /**
     * After a legacy write in the client's world. Legacy code places blocks on both sides, and a write without the "send to clients" flag (2) is one the
     * server tells nobody about: the client had made its own. A modern client takes back every block it changed while it predicted an action unless the
     * server confirms it, so the other cells of a multiblock placed that way vanished on the client, and came back one by one, without their tile
     * entity's data, when a click made the server send them (#667). Such a write counts as confirmed.
     */
    public static void wrote(net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos, int flags) {
        if (level.isClientSide() && ownCopy(flags) && net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) Client.confirm(level, pos);
    }

    /** Whether a write with these flags is left to each side's own copy (the server sends nothing). */
    static boolean ownCopy(int flags) {
        return (flags & net.minecraft.world.level.block.Block.UPDATE_CLIENTS) == 0;
    }

    private static final class Client {
        static void confirm(net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos) {
            if (!(level instanceof net.minecraft.client.multiplayer.ClientLevel client)) return;
            var predictions = client.getBlockStatePredictionHandler();
            if (predictions.isPredicting()) predictions.updateKnownServerState(pos, client.getBlockState(pos));
        }

        static int sequence() {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            return level == null ? 0 : level.getBlockStatePredictionHandler().currentSequence();
        }
    }
}
