package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Worlds of builds from before the number tables (24 December 2026) have no numbers written down: a block or item has the place at which it joined its
 * registry ({@code Registries1122.Reg.mcc$earlier}). The reference is what {@link JoinOrder1122} wrote with the classes of release 0.6.2, the last one
 * before the tables. It never changes: a difference means that such worlds would be read with other numbers, so mend the shim and not the file.
 */
class JoinOrder1122Test {
    /** Calls that let the item of a block join; all want a block in play (or list its kinds). Release 0.6.2 did so in all but getExpDrop. */
    private static final Set<String> MAY_JOIN = Set.of("Block.getDrops/4", "Block.getExpDrop/4", "Block.getItem/3", "Block.getItemDropped/3",
            "Block.getSilkTouchDrop/1", "Block.getSubBlocks/2", "Block.grow/4", "Block.onSheared/4");

    @TempDir Path dir;

    /** A game of its own: in this one other tests have let items join. */
    private List<String> run(String what) throws Exception {
        Path out = dir.resolve(what + ".txt"), log = dir.resolve(what + ".log"), args = dir.resolve(what + ".args");
        Files.writeString(args, "-cp \"" + System.getProperty("java.class.path").replace('\\', '/') + "\"\n", StandardCharsets.UTF_8);
        Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Xmx900m", "-XX:+UseSerialGC", "@" + args,
                JoinOrder1122.class.getName(), what, out.toString()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(240, TimeUnit.SECONDS), "it takes too long");
        } finally {
            process.destroyForcibly();
        }
        assertEquals(0, process.exitValue(), () -> tail(log));
        return Files.readAllLines(out);
    }

    private static String tail(Path log) {
        try {
            List<String> lines = Files.readAllLines(log, StandardCharsets.ISO_8859_1);
            return String.join("\n", lines.subList(Math.max(0, lines.size() - 40), lines.size()));
        } catch (java.io.IOException e) {
            return e.toString();
        }
    }

    @Test
    void theGamesBlocksAndItemsJoinInTheOrderOfTheLastReleaseBeforeTheTables() throws Exception {
        List<String> expected;
        try (var in = JoinOrder1122Test.class.getResourceAsStream("/legacyconnector/numbers/join-order-1122-v0.6.2.txt")) {
            expected = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
        List<String> now = run("walk");
        assertEquals(3, expected.size()); // the blocks, the items without a mod, the items after a mod walked the blocks
        assertEquals(expected.size(), now.size());
        for (int i = 0; i < expected.size(); i++) {
            String[] then = expected.get(i).split(" "), today = now.get(i).split(" ");
            for (int n = 0; n < Math.min(then.length, today.length); n++) {
                assertEquals(then[n], today[n], "line " + (i + 1) + ", place " + n + ": " + then[n] + " had this number in worlds of 0.6.2, " + today[n] + " would get it");
            }
            assertEquals(then.length, today.length, "line " + (i + 1) + ": entries");
        }
    }

    @Test
    void noOtherCallLetsAnItemJoin() throws Exception {
        Set<String> more = new TreeSet<>();
        for (String line : run("calls")) if (!MAY_JOIN.contains(line.split("\t")[0])) more.add(line);
        assertEquals(Set.of(), more, "these calls let items join (Registries1122.gamesItem names an item without that)");
    }
}
