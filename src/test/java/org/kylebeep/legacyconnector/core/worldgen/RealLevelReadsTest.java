package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * A legacy generator's world is the generation region. Shim code that takes the real level from it and reads or writes a position there waits for a chunk
 * that waits for the generator, and the server stands still for good (#770). This looks through the shims for a method that takes the real level and uses
 * a position with it. A new one belongs on the world view ({@code mcc$level()} in 1.7.10, {@code mcc$access()} in 1.12.2 and Beta) or on
 * {@code mcc$liveLevel()}, which is null while a chunk generates; only code no generator reaches is listed here.
 */
class RealLevelReadsTest {
    private static final String BY_POSITION = "\\.(getBlockState|getFluidState|getBlockEntity|setBlock\\w*|getChunk|getChunkAt|getHeight\\w*|removeBlock|destroyBlock"
            + "|addFreshEntity|noCollision|hasNeighborSignal|getSignal\\w*|getDirectSignal\\w*|updateNeighbo\\w*|blockEvent)\\(";

    /** File names whose uses run for a player's click, a dispenser, a tick or the client's drawing, or ask first whether the chunk is there. */
    private static final Set<String> NOT_IN_GENERATION_1122 = Set.of("BlockAnvil", "BlockWorkbench", "BlockFalling", "TileEntityChestRenderer", "TileEntitySkullRenderer",
            "BehaviorDefaultDispenseItem", "BehaviorProjectileDispense", "BlockSourceImpl", "ItemLead", "CommonSynth1122", "Village", "ContainerRepair", "ParticleRain");

    @Test
    void noShimReadsAPositionOfTheRealLevel1710() throws IOException {
        var found = scan("(?:mcc\\$fullLevel\\(\\)|mcc\\$levelObject\\(\\))", Set.of(), "src/main/java/legacyconnector/v1_7_10", "src/main/java/legacyconnector/v1_6_4",
                "src/main/java/org/kylebeep/legacyconnector/v1_7_10", "src/main/java/org/kylebeep/legacyconnector/v1_6_4");
        assertEquals(Set.of(), found);
    }

    @Test
    void noShimReadsAPositionOfTheRealLevel1122() throws IOException {
        var found = scan("(?:mcc\\$level\\(\\)|mcc\\$levelObject\\(\\))", NOT_IN_GENERATION_1122, "src/main/java/legacyconnector/v1_12_2",
                "src/main/java/org/kylebeep/legacyconnector/v1_12_2");
        assertEquals(Set.of(), found);
    }

    @Test
    void theOldCodeWouldBeFound() {
        assertTrue(reads("mcc\\$fullLevel\\(\\)", List.of("Level level = world == null ? null : world.mcc$fullLevel();", "BlockState s = level.getBlockState(pos);"), 0));
        assertTrue(reads("mcc\\$fullLevel\\(\\)", List.of("if (world.mcc$fullLevel() instanceof Level l) {", "l.setBlock(pos, s, 3);"), 0));
        assertTrue(reads("mcc\\$fullLevel\\(\\)", List.of("return world.mcc$fullLevel().getBlockState(pos);"), 0));
    }

    private static Set<String> scan(String getter, Set<String> allowed, String... roots) throws IOException {
        var found = new TreeSet<String>();
        for (String root : roots) {
            Path dir = Path.of(root);
            assertTrue(Files.isDirectory(dir), "run from the project folder: " + dir.toAbsolutePath());
            try (var files = Files.walk(dir)) {
                for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                    String name = file.getFileName().toString().replace(".java", "");
                    if (allowed.contains(name)) continue;
                    List<String> lines = Files.readAllLines(file);
                    for (int i = 0; i < lines.size(); i++) if (reads(getter, lines, i)) found.add(name + ":" + (i + 1) + " " + lines.get(i).strip());
                }
            }
        }
        return found;
    }

    /** Whether the line takes the real level and it, or the variable it goes into, is used with a position before the method ends. */
    private static boolean reads(String getter, List<String> lines, int at) {
        String line = lines.get(at);
        if (line.strip().startsWith("*") || !Pattern.compile(getter).matcher(line).find()) return false;
        if (Pattern.compile(getter + BY_POSITION).matcher(line).find()) return true;
        var taken = Pattern.compile("(\\w+) = [^;=]*(?:[!=]= null [^;=]*)?" + getter + ";|" + getter + " instanceof [\\w.]+ (\\w+)").matcher(line);
        if (!taken.find()) return false;
        String variable = taken.group(1) != null ? taken.group(1) : taken.group(2);
        var use = Pattern.compile("\\b" + variable + BY_POSITION);
        for (int i = at; i < lines.size() && !lines.get(i).startsWith("    }"); i++) if (use.matcher(lines.get(i)).find()) return true;
        return false;
    }
}
