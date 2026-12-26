package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.kylebeep.legacyconnector.v1_16_5.migrate.LateReloadListeners1165;
import org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime;
import org.kylebeep.legacyconnector.v1_20_1.migrate.IdMappings1201;

/**
 * The order of a server's start up to 1.15.2 (Forge 25 to 31, {@code IntegratedServer.initServer} and {@code loadLevel}): the server was about to start,
 * then the world's level data were read (Forge's id mapping event), then its data packs were loaded, with the loaders mods had registered in the first
 * step. Since 1.16 all of it is read before there is a server. What such a mod registered or waits for comes when the event is over.
 */
public final class OldServerStart1152 {
    private OldServerStart1152() {}

    public static void install(Set<String> modIds) {
        if (modIds.stream().noneMatch(id -> Forge1201Runtime.before1165(Forge1201Runtime.sourceVersion(id)))) return;
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ServerAboutToStartEvent e) -> LateReloadListeners1165.starting());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ServerAboutToStartEvent e) -> {
            MinecraftServer server = e.getServer();
            // a client wrote a new world's level data before its server started, which then read them back; a dedicated server had none to read
            if (IdMappings1201.newWorld(server.isDedicatedServer(), server.getWorldData().overworldData().isInitialized())) IdMappings1201.postRead();
            LateReloadListeners1165.started(server.getResourceManager());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> LateReloadListeners1165.stopped());
    }
}
