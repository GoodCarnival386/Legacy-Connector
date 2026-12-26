package org.kylebeep.legacyconnector.core.original;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.core.LegacyPlatform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Converts a chunk of the original game while the game upgrades it. The game's upgrade knows no mod's number: it makes air of one above 255 and reads a
 * lower one as whatever vanilla block got that number after 1.7.10. So the mods' blocks are taken out of the old chunk first and put into the upgraded
 * one. The file on disk changes only when the game saves the chunk; until then every read converts it again.
 */
public final class OriginalChunks {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/OriginalWorld");
    private static final com.mojang.serialization.Codec<PalettedContainer<BlockState>> STATES = PalettedContainer.codecRW(
            Block.BLOCK_STATE_REGISTRY, BlockState.CODEC, PalettedContainer.Strategy.SECTION_STATES, Blocks.AIR.defaultBlockState());

    static Supplier<List<OriginalLane>> lanes = OriginalChunks::ofPlatforms;

    private static final Map<String, Optional<BlockState>> HOSTED = new ConcurrentHashMap<>();
    private static final Set<String> SAID = ConcurrentHashMap.newKeySet();
    private static volatile OriginalIds hostedFor;

    private OriginalChunks() {}

    private static List<OriginalLane> ofPlatforms() {
        List<OriginalLane> out = new ArrayList<>();
        for (LegacyPlatform platform : LegacyMods.platforms()) {
            OriginalLane lane = platform.originalWorld();
            if (lane != null) out.add(lane);
        }
        return out;
    }

    public static Path keptDir(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {
        return OriginalIds.keptDir(dimension.location().getNamespace(), dimension.location().getPath());
    }

    /** A mod block taken out of a chunk. {@code index}: y, z, x within the section, four bits each. */
    private record Taken(int section, int index, String name, int meta) {}

    /**
     * @param chunk the saved chunk as read
     * @param game the game's upgrade of a chunk tag
     * @param keptDir where blocks nobody here hosts are noted, or null
     */
    public static CompoundTag upgrade(CompoundTag chunk, UnaryOperator<CompoundTag> game, Path keptDir) {
        OriginalIds ids = OriginalIds.current();
        if (ids == null || !old(chunk)) return game.apply(chunk);
        CompoundTag stripped;
        List<Taken> taken = new ArrayList<>();
        try {
            stripped = chunk.copy();
            take(stripped.getCompound("Level"), ids, taken);
        } catch (RuntimeException e) {
            LOG.error("The mods' blocks of chunk {} of the original world cannot be read; it is left as the game upgrades it", where(chunk), e);
            return game.apply(chunk);
        }
        if (taken.isEmpty()) return game.apply(chunk);
        CompoundTag upgraded = game.apply(stripped);
        try {
            CompoundTag result = upgraded.copy();
            List<Taken> unplaced = place(result, ids, taken);
            if (!unplaced.isEmpty()) keep(keptDir, chunk, unplaced);
            return result;
        } catch (RuntimeException e) {
            LOG.error("The mods' blocks of chunk {} of the original world cannot be placed; it is left as the game upgrades it", where(chunk), e);
            return game.apply(chunk);
        }
    }

    private static boolean old(CompoundTag chunk) {
        return chunk.contains("Level", Tag.TAG_COMPOUND)
                && (!chunk.contains("DataVersion", Tag.TAG_ANY_NUMERIC) || chunk.getInt("DataVersion") <= OriginalIds.LAST_VERSION);
    }

    private static String where(CompoundTag chunk) {
        CompoundTag level = chunk.getCompound("Level");
        return level.getInt("xPos") + ", " + level.getInt("zPos");
    }

    private static void take(CompoundTag level, OriginalIds ids, List<Taken> out) {
        ListTag sections = level.getList("Sections", Tag.TAG_COMPOUND);
        for (int s = 0; s < sections.size(); s++) {
            CompoundTag section = sections.getCompound(s);
            byte[] blocks = section.getByteArray("Blocks"), data = section.getByteArray("Data"), add = section.getByteArray("Add");
            // an ID extender's section (NotEnoughIDs, JustEnoughIDs): the bytes are not FML's numbers
            if (section.contains("Palette") || blocks.length != 4096 || data.length != 2048 || add.length != 0 && add.length != 2048) continue;
            int y = section.getByte("Y");
            for (int i = 0; i < 4096; i++) {
                int number = (blocks[i] & 0xFF) | (add.length == 0 ? 0 : nibble(add, i) << 8);
                String name = ids.blocks().get(number);
                if (!OriginalIds.ofMod(name)) continue;
                out.add(new Taken(y, i, name, nibble(data, i)));
                blocks[i] = 0;
                clear(data, i);
                if (add.length != 0) clear(add, i);
            }
        }
    }

    private static int nibble(byte[] array, int i) {
        return array[i >> 1] >> ((i & 1) * 4) & 15;
    }

    private static void clear(byte[] array, int i) {
        array[i >> 1] &= (byte) (0xF0 >> ((i & 1) * 4));
    }

    private static BlockState hosted(OriginalIds ids, String name, int meta) {
        if (hostedFor != ids) {
            synchronized (HOSTED) {
                if (hostedFor != ids) {
                    HOSTED.clear();
                    SAID.clear();
                    hostedFor = ids;
                }
            }
        }
        return HOSTED.computeIfAbsent(name + "@" + meta, key -> {
            for (OriginalLane lane : lanes.get()) {
                try {
                    BlockState state = lane.block(name, meta);
                    if (state != null && !state.isAir()) return Optional.of(state);
                } catch (RuntimeException | LinkageError e) {
                    LOG.warn("The block {} with metadata {} of the original world cannot be made", name, meta, e);
                }
            }
            if (SAID.add(name)) LOG.warn("No mod here has the block {} of the original world; its places are noted and left empty", name);
            return Optional.empty();
        }).orElse(null);
    }

    /** Puts what was taken into the upgraded chunk; returns what has no block here. */
    private static List<Taken> place(CompoundTag upgraded, OriginalIds ids, List<Taken> taken) {
        List<Taken> unplaced = new ArrayList<>();
        Map<Integer, List<Taken>> bySection = new HashMap<>();
        for (Taken t : taken) bySection.computeIfAbsent(t.section, k -> new ArrayList<>()).add(t);
        ListTag sections = upgraded.getList("sections", Tag.TAG_COMPOUND);
        upgraded.put("sections", sections);
        bySection.forEach((y, list) -> {
            CompoundTag section = null;
            for (int i = 0; i < sections.size(); i++) if (sections.getCompound(i).getByte("Y") == y) section = sections.getCompound(i);
            PalettedContainer<BlockState> states = section != null && section.contains("block_states", Tag.TAG_COMPOUND)
                    ? STATES.parse(NbtOps.INSTANCE, section.getCompound("block_states")).getOrThrow()
                    : new PalettedContainer<>(Block.BLOCK_STATE_REGISTRY, Blocks.AIR.defaultBlockState(), PalettedContainer.Strategy.SECTION_STATES);
            boolean changed = false;
            for (Taken t : list) {
                BlockState state = hosted(ids, t.name, t.meta);
                if (state == null) {
                    unplaced.add(t);
                    continue;
                }
                states.getAndSetUnchecked(t.index & 15, t.index >> 8, t.index >> 4 & 15, state);
                changed = true;
            }
            if (!changed) return;
            if (section == null) {
                section = new CompoundTag();
                section.putByte("Y", (byte) y.intValue());
                sections.add(section);
            }
            section.put("block_states", STATES.encodeStart(NbtOps.INSTANCE, states).getOrThrow());
        });
        return unplaced;
    }

    /** What could not be placed, one file a chunk: position, name and metadata. Written again with every conversion of the chunk. */
    private static void keep(Path keptDir, CompoundTag chunk, List<Taken> unplaced) {
        if (keptDir == null) return;
        CompoundTag level = chunk.getCompound("Level");
        ListTag blocks = new ListTag();
        for (Taken t : unplaced) {
            CompoundTag e = new CompoundTag();
            e.putInt("x", level.getInt("xPos") * 16 + (t.index & 15));
            e.putInt("y", t.section * 16 + (t.index >> 8));
            e.putInt("z", level.getInt("zPos") * 16 + (t.index >> 4 & 15));
            e.putString("name", t.name);
            e.putByte("meta", (byte) t.meta);
            blocks.add(e);
        }
        CompoundTag out = new CompoundTag();
        out.put("blocks", blocks);
        try {
            Files.createDirectories(keptDir);
            NbtIo.writeCompressed(out, keptDir.resolve("c." + level.getInt("xPos") + "." + level.getInt("zPos") + ".nbt"));
        } catch (IOException e) {
            LOG.warn("The blocks of chunk {} without a mod here could not be noted", where(chunk), e);
        }
    }
}
