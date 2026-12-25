package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.cpw.mods.fml.common.DummyModContainer;
import legacyconnector.v1_7_10.cpw.mods.fml.common.LoadController;
import legacyconnector.v1_7_10.cpw.mods.fml.common.Loader;
import legacyconnector.v1_7_10.cpw.mods.fml.common.ModMetadata;
import legacyconnector.v1_7_10.cpw.mods.fml.common.event.FMLPreInitializationEvent;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.core.LegacyModRecord;

/** A coremod's container asks its preInit event for its config file, as PowerCrystalsCore does (#310). */
public class CoreContainerPreInitTest {
    public static final class Core extends DummyModContainer {
        final List<FMLPreInitializationEvent> heard = new ArrayList<>();

        Core(String id) {
            super(new ModMetadata());
            getMetadata().modId = id;
            mcc$source = new File(id + ".jar");
        }

        @Override
        public boolean registerBus(EventBus bus, LoadController controller) {
            bus.register(this);
            return true;
        }

        @Subscribe
        public void preInit(FMLPreInitializationEvent event) {
            heard.add(event);
        }
    }

    @BeforeAll
    static void folder(@TempDir java.nio.file.Path gameDir) {
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(gameDir);
    }

    @Test
    void eachContainerHearsAnEventOfItsOwn() {
        Core a = new Core("TestCoreA"), b = new Core("TestCoreB");
        Loader.mcc$registerCoreModBus(a);
        Loader.mcc$registerCoreModBus(b);
        Loader.mcc$postToCoreModBuses(new FMLPreInitializationEvent((LegacyModRecord) null));
        for (Core core : List.of(a, b)) {
            assertEquals(1, core.heard.size());
            var event = core.heard.get(0);
            assertSame(core.getMetadata(), event.getModMetadata());
            assertEquals(core.getModId() + ".cfg", event.getSuggestedConfigurationFile().getName());
            assertEquals(core.getSource(), event.getSourceFile());
            assertEquals(core.getModId(), event.getModLog().getName());
        }
    }
}
