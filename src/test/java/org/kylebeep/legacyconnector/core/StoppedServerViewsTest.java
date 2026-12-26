package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.core.worldgen.RegionRef;

/** A world view an old mod keeps in a static field must not keep the levels of a server that has stopped. */
class StoppedServerViewsTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static ServerLevel level(MinecraftServer server) throws ReflectiveOperationException {
        var level = Allocated.of(ServerLevel.class);
        Allocated.set(level, ServerLevel.class, "server", server);
        Allocated.set(level, net.minecraft.world.level.Level.class, "dimension", net.minecraft.world.level.Level.NETHER);
        return level;
    }

    private static boolean collected(WeakReference<?> ref) throws InterruptedException {
        for (int i = 0; i < 50 && ref.get() != null; i++) {
            System.gc();
            Thread.sleep(20);
        }
        return ref.get() == null;
    }

    private static void letsGo(Function<LevelAccessor, StoppedServerViews.View> wrap) throws Exception {
        var server = Allocated.of(DedicatedServer.class);
        var other = Allocated.of(DedicatedServer.class);
        ServerLevel level = level(server);
        var ref = new WeakReference<>(level);
        StoppedServerViews.View view = wrap.apply(level);
        assertSame(level, view.mcc$standsOn());
        StoppedServerViews.letGo(other);
        assertSame(level, view.mcc$standsOn(), "another server stopped");
        StoppedServerViews.letGo(server);
        level = null;
        assertTrue(collected(ref), "the view a mod kept holds the level of the stopped server");
        assertNull(view.mcc$standsOn());
    }

    @Test
    void aKeptWorldOfOneSevenTenLetsItsLevelGo() throws Exception {
        letsGo(level -> new legacyconnector.v1_7_10.net.minecraft.world.World(level) {});
    }

    @Test
    void aKeptWorldOfOneTwelveTwoLetsItsLevelGo() throws Exception {
        letsGo(level -> new legacyconnector.v1_12_2.net.minecraft.world.World(level) {});
    }

    private static final List<Function<LevelAccessor, StoppedServerViews.View>> SHIMS = List.of(
            access -> new legacyconnector.v1_7_10.net.minecraft.world.World(access) {},
            access -> new legacyconnector.v1_12_2.net.minecraft.world.World(access) {});

    private static WorldGenRegion region(ServerLevel level) throws ReflectiveOperationException {
        var region = Allocated.of(WorldGenRegion.class);
        Allocated.set(region, WorldGenRegion.class, "level", level);
        return region;
    }

    /** Weakly held objects stay until a full collection with ZGC, so a list of all views kept every region of the last minutes with its chunks. */
    @Test
    void theViewOfARegionIsNotInTheList() throws Exception {
        for (var shim : SHIMS) {
            ServerLevel level = level(Allocated.of(DedicatedServer.class));
            WorldGenRegion region = region(level);
            StoppedServerViews.View view = shim.apply(region);
            assertFalse(StoppedServerViews.tracked(view));
            assertTrue(StoppedServerViews.tracked(shim.apply(level)), "the level's own view");
            assertNotNull(view.mcc$standsOn());
            assertFalse(StoppedServerViews.tracked(view), "used while its region is there");
            java.lang.ref.Reference.reachabilityFence(region);
        }
    }

    @Test
    void aKeptViewOfARegionLetsTheLevelGoWithItsServer() throws Exception {
        for (boolean usedLater : new boolean[] {false, true}) {
            for (var shim : SHIMS) {
                var server = Allocated.of(DedicatedServer.class);
                ServerLevel level = level(server);
                WorldGenRegion region = region(level);
                StoppedServerViews.View view = shim.apply(region);
                var land = new WeakReference<>(region);
                region = null;
                assertTrue(collected(land), "the region");
                if (usedLater) {
                    assertSame(level, access(view), "the full level answers");
                    assertTrue(StoppedServerViews.tracked(view));
                    StoppedServerViews.letGo(Allocated.of(DedicatedServer.class));
                    assertSame(level, access(view), "another server stopped");
                }
                StoppedServerViews.letGo(server);
                var ref = new WeakReference<>(level);
                level = null;
                assertTrue(collected(ref), "the level of the stopped server");
                assertNull(access(view));
            }
        }
    }

    private static LevelAccessor access(StoppedServerViews.View view) {
        return view instanceof legacyconnector.v1_12_2.net.minecraft.world.World w ? w.mcc$access()
                : ((legacyconnector.v1_7_10.net.minecraft.world.World) view).mcc$access();
    }

    @Test
    void theAccessorStaysWhileSomebodyElseHoldsTheLevel() throws Exception {
        ServerLevel level = level(Allocated.of(DedicatedServer.class));
        var ref = new RegionRef(level);
        ref.letGo();
        assertSame(level, ref.get());
        ref.letGo();
        assertSame(level, ref.get(), "twice");
    }
}
