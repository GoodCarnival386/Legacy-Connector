package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiPlayerInfo;
import org.kylebeep.legacyconnector.core.GameList;
import org.kylebeep.legacyconnector.core.LevelMoves;
import org.kylebeep.legacyconnector.core.ServerListed;

/** {@code NetHandlerPlayClient.playerInfoList}: one list for each connection, kept up with the players the server lists. */
public final class PlayerInfoList1710 {
    private PlayerInfoList1710() {}

    private static java.lang.ref.WeakReference<Object> connectionOf = new java.lang.ref.WeakReference<>(null);
    private static ServerListed<GuiPlayerInfo> listed;
    private static final GameList<GuiPlayerInfo> LIST = new GameList<>(PlayerInfoList1710::now,
            () -> LevelMoves.tick(net.minecraft.client.Minecraft.getInstance().level));

    public static List<GuiPlayerInfo> list() {
        return LIST;
    }

    private static synchronized java.util.ArrayList<GuiPlayerInfo> now() {
        var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
        if (connection == null) return new java.util.ArrayList<>();
        if (connectionOf.get() != connection) {
            connectionOf = new java.lang.ref.WeakReference<>(connection);
            listed = new ServerListed<>(e -> e.name, GuiPlayerInfo::new, (e, latency) -> e.responseTime = latency);
        }
        Map<String, Integer> names = new LinkedHashMap<>();
        for (var info : connection.getListedOnlinePlayers()) names.put(info.getProfile().getName(), info.getLatency());
        return listed.update(names);
    }
}
