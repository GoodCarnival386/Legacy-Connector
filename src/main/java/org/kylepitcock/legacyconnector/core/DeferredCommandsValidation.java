package org.kylepitcock.legacyconnector.core;

import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.commands.Commands;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The development-only command check that {@code CommandsValidateDeferMixin} moved past mod loading: runs {@code Commands.validate()} once when the
 * first server starts (every registry is filled by then) and logs what it finds instead of stopping the game, since a production game never runs it.
 */
public final class DeferredCommandsValidation {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector");
    private static final AtomicBoolean PENDING = new AtomicBoolean();

    private DeferredCommandsValidation() {
    }

    public static void defer() {
        if (!PENDING.compareAndSet(false, true)) return;
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> run());
    }

    static void run() {
        if (!PENDING.compareAndSet(true, false)) return;
        try {
            Commands.validate();
            LOG.info("Command validation (development check, deferred past mod loading): ok");
        } catch (RuntimeException e) {
            LOG.error("Command validation (development check, deferred past mod loading; a production game does not run it) failed: {}", e.getMessage());
        }
    }
}
