package org.kylebeep.legacyconnector.core.original;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** FML's table of an original world is read, and stays with the world once the game has dropped FML's own. */
class OriginalIdsTest {
    @TempDir
    Path world;

    private static ListTag table(Object... pairs) {
        ListTag list = new ListTag();
        for (int i = 0; i < pairs.length; i += 2) {
            CompoundTag e = new CompoundTag();
            e.putString("K", (String) pairs[i]);
            e.putInt("V", (Integer) pairs[i + 1]);
            list.add(e);
        }
        return list;
    }

    private static CompoundTag level(CompoundTag fml, Integer dataVersion) {
        CompoundTag root = new CompoundTag();
        CompoundTag data = new CompoundTag();
        if (dataVersion != null) data.putInt("DataVersion", dataVersion);
        root.put("Data", data);
        if (fml != null) root.put("FML", fml);
        return root;
    }

    private static CompoundTag seven() {
        CompoundTag fml = new CompoundTag();
        fml.put("ItemData", table("\u0001minecraft:stone", 1, "\u0001IronChest:BlockIronChest", 200, "\u0002IronChest:BlockIronChest", 200, "\u0002somemod:ingot", 4500));
        return level(fml, null);
    }

    @Test
    void bothShapesAreRead() {
        OriginalIds ids = OriginalIds.read(seven());
        assertEquals(Map.of(1, "minecraft:stone", 200, "IronChest:BlockIronChest"), ids.blocks());
        assertEquals("somemod:ingot", ids.items().get(4500));

        CompoundTag blocks = new CompoundTag();
        blocks.put("ids", table("other:machine", 300));
        CompoundTag registries = new CompoundTag();
        registries.put("minecraft:blocks", blocks);
        CompoundTag fml = new CompoundTag();
        fml.put("Registries", registries);
        assertEquals(Map.of(300, "other:machine"), OriginalIds.read(level(fml, 1343)).blocks());

        assertNull(OriginalIds.read(level(fml, 3955)), "newer than any original world");
        assertNull(OriginalIds.read(level(null, 1343)), "no Forge");
    }

    @Test
    void theTableStaysWithTheWorld() throws IOException {
        Path file = world.resolve("level.dat");
        NbtIo.writeCompressed(seven(), file);
        OriginalIds.onLevelRead(seven(), file);
        assertNotNull(OriginalIds.current());

        CompoundTag written = level(null, 3955);
        OriginalIds.onLevelWrite(written, file);
        NbtIo.writeCompressed(written, file);
        OriginalIds.onLevelRead(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()), file);
        assertEquals("IronChest:BlockIronChest", OriginalIds.current().blocks().get(200));
        assertEquals("somemod:ingot", OriginalIds.current().items().get(4500));
    }

    @Test
    void aRenameKeepsItAndOtherWorldsGetNothing() throws IOException {
        Path file = world.resolve("level.dat");
        NbtIo.writeCompressed(seven(), file);
        OriginalIds.onLevelRead(level(null, 3955), world.resolve("another.dat"));
        assertNull(OriginalIds.current());

        CompoundTag renamed = level(null, 3955);
        OriginalIds.onLevelWrite(renamed, file);
        assertNotNull(OriginalIds.read(renamed), "written although the world was never opened");

        CompoundTag modern = level(null, 3955);
        OriginalIds.onLevelWrite(modern, world.resolve("another.dat"));
        assertFalse(modern.contains(OriginalIds.KEY));
    }
}
