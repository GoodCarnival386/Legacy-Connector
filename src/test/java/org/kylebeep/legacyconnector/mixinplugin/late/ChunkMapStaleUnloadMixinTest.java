package org.kylebeep.legacyconnector.mixinplugin.late;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The unload order of a chunk that is wanted again, run by the game's own {@code ChunkMap} with and without the mixin. */
class ChunkMapStaleUnloadMixinTest {
    @Test
    void theGameItselfNeverGetsToTheEndOfTheQueue(@TempDir Path dir) throws Exception {
        assertEquals(List.of("stale stopping queued 1 ended false left 1", "stale running queued 1 ended false left 1", "pending stopping queued 1 ended false left 1",
                "stale flush hangs", "stale slice ended left 1", "stale settling queued 1 ended false left 1", "sequences played true stuck true lost 0 twice 0"),
                orders(dir, null));
    }

    @Test
    void stoppingAndFlushingDropOnlyTheOrderWithNothingToDo(@TempDir Path dir) throws Exception {
        PutBackHooks1165MixinTest.applied(dir, "ChunkMapStaleUnloadMixin", "net.minecraft.server.level.ChunkMap");
        assertEquals(List.of("stale stopping queued 1 ended true left 0", "stale running queued 1 ended false left 1", "pending stopping queued 1 ended false left 1",
                "stale flush ended at the worker true left 0, next order queued 1", "stale slice ended left 1", "stale settling queued 1 ended true left 0", "sequences played true stuck false lost 0 twice 0"),
                orders(dir, dir.resolve("out.class")));
    }

    private static List<String> orders(Path dir, Path chunkMap) throws Exception {
        Path root = dir.resolve("game"), out = dir.resolve("orders.txt"), log = dir.resolve("orders.log"), argFile = dir.resolve("orders.args");
        Path target = root.resolve("net/minecraft/server/level/ChunkMap.class");
        Files.createDirectories(target.getParent());
        if (chunkMap != null) Files.copy(chunkMap, target);
        String cp = (root + File.pathSeparator + System.getProperty("java.class.path")).replace('\\', '/');
        Files.writeString(argFile, "-Xmx512m\n-cp\n\"" + cp + "\"\n");
        Process p = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "@" + argFile, StaleUnloadRun.class.getName(),
                out.toString(), "6", Boolean.toString(chunkMap != null)).directory(dir.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!p.waitFor(180, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            throw new AssertionError("timed out: " + Files.readString(log));
        }
        assertEquals(0, p.exitValue(), Files.readString(log));
        return Files.readAllLines(out);
    }
}
