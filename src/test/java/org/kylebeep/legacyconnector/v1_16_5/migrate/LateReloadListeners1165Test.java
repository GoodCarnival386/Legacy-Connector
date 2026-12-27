package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** A loader a mod of 1.13.2 to 1.15.2 registers while its server is about to start takes part in the world's first load, once. */
class LateReloadListeners1165Test {
    private final List<String> ran = new ArrayList<>();

    @AfterEach
    void stop() {
        LateReloadListeners1165.stopped();
    }

    private ResourceManagerReloadListener loader(String name) {
        return manager -> ran.add(name + (manager == ResourceManager.Empty.INSTANCE ? "" : " with other resources"));
    }

    @Test
    void aLoaderOfTheStartRunsOnceWhenEveryModHeardIt() {
        LateReloadListeners1165.starting();
        LateReloadListeners1165.ofOldServer(null).registerReloadListener((ResourceManagerReloadListener) manager -> {
            throw new IllegalStateException("a mod's own fault");
        });
        LateReloadListeners1165.ofOldServer(null).registerReloadListener(loader("a"));
        // 1.16 had loaded the data before its server started
        new LateReloadListeners1165(() -> null).registerReloadListener(loader("1.16"));
        assertEquals(List.of(), ran);
        LateReloadListeners1165.started(ResourceManager.Empty.INSTANCE);
        LateReloadListeners1165.started(ResourceManager.Empty.INSTANCE);
        assertEquals(List.of("a"), ran);
    }

    @Test
    void aLoaderOfARunningServerWaitsForTheNextReload() {
        LateReloadListeners1165.starting();
        LateReloadListeners1165.started(ResourceManager.Empty.INSTANCE);
        LateReloadListeners1165.ofOldServer(null).registerReloadListener(loader("b"));
        assertEquals(List.of(), ran);
    }
}
