package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A mod's saved data that asks the world for tile entities while it is read (a network that finds its members again) waits for their chunks, and the
 * workers that make those chunks read saved data themselves: the structures of the dimension. Both have to go on.
 */
class SavedDataChunkWaitTest {
    @TempDir
    Path dir;

    /** What the reading thread does in the middle of {@code readFromNBT}; null: nothing. */
    private static volatile Runnable whileReading;

    public static class Old extends legacyconnector.v1_7_10.net.minecraft.world.WorldSavedData {
        int day;

        public Old(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
            day = tag.getInteger("day");
            during();
        }

        @Override
        public void writeToNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
            tag.setInteger("day", day);
        }
    }

    public static class New extends legacyconnector.v1_12_2.net.minecraft.world.storage.WorldSavedData {
        int day;

        public New(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
            day = tag.getInteger("day");
            during();
        }

        @Override
        public legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound writeToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
            tag.setInteger("day", day);
            during();
            return tag;
        }
    }

    private static void during() {
        Runnable now = whileReading;
        whileReading = null; // once: the worker reads without it
        if (now != null) now.run();
    }

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @AfterEach
    void finish() {
        whileReading = null;
        net.neoforged.neoforge.common.IOUtilities.waitUntilIOWorkerComplete();
    }

    private DimensionDataStorage storage() {
        return new DimensionDataStorage(dir.toFile(), null, RegistryAccess.EMPTY);
    }

    private static legacyconnector.v1_7_10.net.minecraft.world.storage.MapStorage old(DimensionDataStorage s) {
        return new legacyconnector.v1_7_10.net.minecraft.world.storage.MapStorage(s);
    }

    private static legacyconnector.v1_12_2.net.minecraft.world.storage.MapStorage now(DimensionDataStorage s) {
        return new legacyconnector.v1_12_2.net.minecraft.world.storage.MapStorage(s);
    }

    /** Files of both names as an earlier session left them. */
    private void saved(boolean legacy1710) {
        var s = storage();
        if (legacy1710) {
            var data = old(s);
            for (String name : List.of("network", "structures")) {
                var d = new Old(name);
                d.day = 7;
                d.markDirty();
                data.setData(name, d);
            }
        } else {
            var data = now(s);
            for (String name : List.of("network", "structures")) {
                var d = new New(name);
                d.day = 7;
                d.markDirty();
                data.setData(name, d);
            }
        }
        s.save();
        net.neoforged.neoforge.common.IOUtilities.waitUntilIOWorkerComplete();
    }

    /** This thread waits for a chunk, as the server thread does, which is there when {@code work} is through on a worker. */
    private static void chunkMadeBy(Runnable work, AtomicReference<String> fault) {
        var worker = new Thread(() -> {
            try {
                work.run();
            } catch (Throwable t) {
                fault.set("the worker failed: " + t);
            }
        });
        worker.setDaemon(true);
        worker.start();
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
        LegacyModLocks.lending(() -> !worker.isAlive(), until -> {
            while (!until.getAsBoolean()) {
                if (System.nanoTime() - end >= 0) {
                    fault.set("the worker never got its saved data");
                    return;
                }
                Thread.yield();
            }
        });
    }

    @Test
    void aWorkerReadsOtherDataWhile1710WaitsForItsChunk() {
        saved(true);
        var data = old(storage());
        var fault = new AtomicReference<String>();
        var seen = new AtomicReference<Object>();
        whileReading = () -> chunkMadeBy(() -> seen.set(data.loadData(Old.class, "structures")), fault);
        var network = (Old) data.loadData(Old.class, "network");
        assertEquals(null, fault.get());
        assertEquals(7, network.day);
        assertEquals(7, ((Old) seen.get()).day);
        assertSame(seen.get(), data.loadData(Old.class, "structures"));
        assertEquals(2, data.loadedDataList.size());
    }

    @Test
    void aWorkerReadsOtherDataWhile1122WaitsForItsChunk() {
        saved(false);
        var data = now(storage());
        var fault = new AtomicReference<String>();
        var seen = new AtomicReference<Object>();
        whileReading = () -> chunkMadeBy(() -> seen.set(data.getOrLoadData(New.class, "structures")), fault);
        var network = (New) data.getOrLoadData(New.class, "network");
        assertEquals(null, fault.get());
        assertEquals(7, network.day);
        assertEquals(7, ((New) seen.get()).day);
        assertSame(seen.get(), data.getOrLoadData(New.class, "structures"));
    }

    /** The old game made the chunk in the middle of the read, and what it asked for there was read again. There is one object afterwards. */
    @Test
    void aWorkerAsksForTheVeryDataThatIsBeingRead() {
        saved(true);
        var data = old(storage());
        var fault = new AtomicReference<String>();
        var seen = new AtomicReference<Object>();
        whileReading = () -> chunkMadeBy(() -> seen.set(data.loadData(Old.class, "network")), fault);
        Object mine = data.loadData(Old.class, "network");
        assertEquals(null, fault.get());
        assertNotNull(seen.get());
        assertSame(seen.get(), mine);
        assertSame(mine, data.loadData(Old.class, "network"));
        assertEquals(1, data.loadedDataList.size());
    }

    /** What a mod makes the data while it is still being read stays the data, in the game and in the file. */
    @Test
    void dataSetMeanwhileStays() {
        saved(true);
        var s = storage();
        var data = old(s);
        var fault = new AtomicReference<String>();
        var other = new Old("network");
        other.day = 12;
        other.markDirty();
        whileReading = () -> chunkMadeBy(() -> data.setData("network", other), fault);
        assertSame(other, data.loadData(Old.class, "network"));
        assertEquals(null, fault.get());
        s.save();
        net.neoforged.neoforge.common.IOUtilities.waitUntilIOWorkerComplete();
        assertEquals(12, ((Old) old(storage()).loadData(Old.class, "network")).day);
    }

    /** {@code saveData} runs the mod's {@code writeToNBT}, which may ask for tile entities as well. */
    @Test
    void aWorkerReadsOtherDataWhile1122WritesOne() {
        saved(false);
        var data = now(storage());
        var network = (New) data.getOrLoadData(New.class, "network");
        var fault = new AtomicReference<String>();
        whileReading = () -> chunkMadeBy(() -> data.getOrLoadData(New.class, "structures"), fault);
        data.saveData(network);
        assertEquals(null, fault.get());
    }

    @Test
    void firstReadsOfManyThreadsGiveOneObjectAndIdsAreNeverGivenTwice() throws Exception {
        saved(true);
        var data = old(storage());
        var objects = java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Object, Boolean>()));
        var ids = java.util.Collections.synchronizedList(new java.util.ArrayList<Integer>());
        var threads = new java.util.ArrayList<Thread>();
        for (int i = 0; i < 8; i++) {
            var t = new Thread(() -> {
                objects.add(data.loadData(Old.class, "network"));
                for (int n = 0; n < 50; n++) ids.add(data.getUniqueDataId("map"));
            });
            threads.add(t);
            t.start();
        }
        for (var t : threads) {
            t.join(20_000);
            assertFalse(t.isAlive());
        }
        assertEquals(1, objects.size());
        assertEquals(400, ids.size());
        assertEquals(400, new HashSet<>(ids).size());
    }
}
