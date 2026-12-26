package org.kylebeep.legacyconnector.compat.waila;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.file.Path;
import java.util.List;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** Waila's override providers name another entity than the one the crosshair hits, in 1.7.10's shape and in 1.12.2's. */
class WailaOverrideTest {
    @BeforeAll
    static void boot(@TempDir Path gameDir) {
        GameForTests.boot();
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(gameDir);
    }

    /** A provider with only an override; the rest leaves the lines alone. */
    private record Points1710(legacyconnector.v1_7_10.net.minecraft.entity.Entity to) implements legacyconnector.v1_7_10.mcp.mobius.waila.api.IWailaEntityProvider {
        @Override
        public legacyconnector.v1_7_10.net.minecraft.entity.Entity getWailaOverride(legacyconnector.v1_7_10.mcp.mobius.waila.api.IWailaEntityAccessor accessor,
                legacyconnector.v1_7_10.mcp.mobius.waila.api.IWailaConfigHandler config) {
            return to;
        }

        @Override
        public List<String> getWailaHead(legacyconnector.v1_7_10.net.minecraft.entity.Entity entity, List<String> tip,
                legacyconnector.v1_7_10.mcp.mobius.waila.api.IWailaEntityAccessor accessor, legacyconnector.v1_7_10.mcp.mobius.waila.api.IWailaConfigHandler config) {
            return tip;
        }

        @Override
        public List<String> getWailaBody(legacyconnector.v1_7_10.net.minecraft.entity.Entity entity, List<String> tip,
                legacyconnector.v1_7_10.mcp.mobius.waila.api.IWailaEntityAccessor accessor, legacyconnector.v1_7_10.mcp.mobius.waila.api.IWailaConfigHandler config) {
            return tip;
        }

        @Override
        public List<String> getWailaTail(legacyconnector.v1_7_10.net.minecraft.entity.Entity entity, List<String> tip,
                legacyconnector.v1_7_10.mcp.mobius.waila.api.IWailaEntityAccessor accessor, legacyconnector.v1_7_10.mcp.mobius.waila.api.IWailaConfigHandler config) {
            return tip;
        }
    }

    @Test
    void theFirstProviderOfTheClassSaysWhatIsShown() throws ReflectiveOperationException {
        var item = Allocated.of(legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem.class);
        var orb = Allocated.of(legacyconnector.v1_7_10.net.minecraft.entity.item.EntityXPOrb.class);
        var reg = WailaBridge.INSTANCE;
        try {
            reg.registerOverrideEntityProvider(new Points1710(orb), item.getClass());
            reg.registerOverrideEntityProvider(new Points1710(null), item.getClass());
            reg.registerOverrideEntityProvider(new Points1710(null), orb.getClass());
            assertSame(orb, reg.shownFor(item, null));
            assertNull(reg.shownFor(orb, null));
            reg.entityOverride.clear();
            assertSame(item, reg.shownFor(item, null));
        } finally {
            reg.entityOverride.clear();
        }
    }

    @Test
    void the1122OneToo() throws ReflectiveOperationException {
        var item = Allocated.of(legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem.class);
        var orb = Allocated.of(legacyconnector.v1_12_2.net.minecraft.entity.item.EntityXPOrb.class);
        var reg = legacyconnector.v1_12_2.mcp.mobius.waila.api.impl.ModuleRegistrar.instance();
        try {
            reg.registerOverrideEntityProvider(new legacyconnector.v1_12_2.mcp.mobius.waila.api.IWailaEntityProvider() {
                @Override
                public legacyconnector.v1_12_2.net.minecraft.entity.Entity getWailaOverride(legacyconnector.v1_12_2.mcp.mobius.waila.api.IWailaEntityAccessor accessor,
                        legacyconnector.v1_12_2.mcp.mobius.waila.api.IWailaConfigHandler config) {
                    return orb;
                }
            }, item.getClass());
            assertSame(orb, reg.mcc$shownFor(item, null));
            assertSame(orb, reg.mcc$shownFor(orb, null));
        } finally {
            reg.entityOverride.clear();
        }
    }
}
