package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.datafix.DataFixesManager;
import legacyconnector.v1_12_2.net.minecraft.util.datafix.FixTypes;
import legacyconnector.v1_12_2.net.minecraft.util.datafix.IFixableData;
import legacyconnector.v1_12_2.net.minecraftforge.common.util.CompoundDataFixer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.kylebeep.legacyconnector.core.original.OriginalIds;
import org.junit.jupiter.api.Test;

/** Mods' data fixes over the layer's own saves and over an original chunk. */
class DataFix1122Test {
    private static IFixableData fix(int version, java.util.function.Consumer<NBTTagCompound> change) {
        return new IFixableData() {
            @Override
            public int getFixVersion() {
                return version;
            }

            @Override
            public NBTTagCompound fixTagCompound(NBTTagCompound c) {
                change.accept(c);
                return c;
            }
        };
    }

    /**
     * {@code lc_test} counts its runs on tile entities and entities and renames one old id. {@code lc_tool} fixes an item as one mod fixes its
     * hammer: the wear moves from a key of its own to {@code Damage}, without asking whether the key is still there.
     */
    private static CompoundDataFixer fixer() {
        OriginalIds.onServerStopped(); // another test may have left a world read
        var fixer = new CompoundDataFixer();
        var mod = fixer.init("lc_test", 2);
        mod.registerFix(FixTypes.BLOCK_ENTITY, fix(2, c -> {
            if (c.getString("id").equals("minecraft:old")) c.setString("id", "lc_test:new");
            c.setInteger("runs", c.getInteger("runs") + 1);
        }));
        mod.registerFix(FixTypes.ENTITY, fix(2, c -> {
            c.setInteger("runs", c.getInteger("runs") + 1);
            c.setString("seen", c.getString("id"));
        }));
        fixer.init("lc_tool", 1).registerFix(FixTypes.ITEM_INSTANCE, fix(1, c -> {
            if (!c.getString("id").equals("lc_tool:hammer")) return;
            NBTTagCompound tag = c.getCompoundTag("tag");
            int wear = tag.getInteger("hammerDmg");
            tag.removeTag("hammerDmg");
            tag.setInteger("Damage", wear);
        }));
        fixer.registerVanillaWalker(FixTypes.BLOCK_ENTITY, (f, c, v) -> DataFixesManager.processInventory(f, c, v, "Items"));
        return fixer;
    }

    /** A tile entity holding a hammer in the current format: its wear is in {@code Damage}. */
    private static CompoundTag tile(String id) {
        var tag = new CompoundTag();
        tag.putString("id", id);
        var wear = new CompoundTag();
        wear.putInt("Damage", 40);
        var hammer = new CompoundTag();
        hammer.putString("id", "lc_tool:hammer");
        hammer.put("tag", wear);
        var items = new ListTag();
        items.add(hammer);
        tag.put("Items", items);
        return tag;
    }

    private static int wear(CompoundTag tile) {
        return tile.getList("Items", 10).getCompound(0).getCompound("tag").getInt("Damage");
    }

    private static CompoundTag holder(int test, int tool) {
        var forge = new CompoundTag();
        forge.putInt("lc_test", test);
        forge.putInt("lc_tool", tool);
        var holder = new CompoundTag();
        holder.put("ForgeDataVersion", forge);
        return holder;
    }

    private static final java.util.function.Predicate<String> REGISTERED = "lc_test:new"::equals;

    @Test
    void aStampedTileIsNotFixedTwice() {
        var fixer = fixer();
        var saved = tile("minecraft:old");
        var old = saved.copy();
        var first = DataFix1122.tile(fixer, saved, holder(1, 1), REGISTERED);
        assertEquals("lc_test:new", first.getString("id"));
        assertEquals(1, first.getInt("runs"));
        assertEquals(old, saved);
        assertFalse(first.contains("DataVersion"));
        assertFalse(first.contains("ForgeDataVersion"));

        var stamp = new CompoundTag();
        DataFix1122.stamp(fixer, stamp);
        assertEquals(2, stamp.getCompound("ForgeDataVersion").getInt("lc_test"));
        assertEquals(1, stamp.getCompound("ForgeDataVersion").getInt("lc_tool"));
        assertSame(first, DataFix1122.tile(fixer, first, stamp, REGISTERED));
    }

    @Test
    void aTileStampedBeforeAnItemFixGetsItOnce() {
        var saved = tile("lc_test:new");
        var wear = saved.getList("Items", 10).getCompound(0).getCompound("tag");
        wear.remove("Damage");
        wear.putInt("hammerDmg", 40);
        assertEquals(40, wear(DataFix1122.tile(fixer(), saved, holder(2, 0), REGISTERED)));
    }

    @Test
    void anUnstampedTileUnderARegisteredIdIsUntouched() {
        var saved = tile("lc_test:new");
        var old = saved.copy();
        var out = DataFix1122.tile(fixer(), saved, new CompoundTag(), REGISTERED);
        assertSame(saved, out);
        assertEquals(old, out);
        assertEquals(40, wear(out));
    }

    @Test
    void anUnstampedTileUnderAGoneIdIsRenamedButWhatItHoldsIsUntouched() {
        var saved = tile("minecraft:old");
        var out = DataFix1122.tile(fixer(), saved, new CompoundTag(), REGISTERED);
        assertEquals("lc_test:new", out.getString("id"));
        assertEquals(40, wear(out));
        assertEquals("minecraft:old", saved.getString("id"));
    }

    @Test
    void anUnstampedTileNoFixRenamesIsUntouched() {
        var saved = tile("minecraft:unknown");
        assertSame(saved, DataFix1122.tile(fixer(), saved, new CompoundTag(), REGISTERED));
    }

    @Test
    void aTileSetAsideAtTheConversionIsFixedWhenItsModIsBack() {
        var fixer = fixer();
        // kept without a record: no fixer was there, so nothing has run
        var hosted = new CompoundTag();
        hosted.put("legacy", tile("minecraft:old"));
        DataFix1122.asOf(hosted, tile("minecraft:old"));
        assertEquals(1, DataFix1122.tile(fixer, hosted.getCompound("legacy"), hosted, REGISTERED).getInt("runs"));

        // kept after the fixes of both mods ran: they do not run again
        var kept = tile("lc_test:new");
        DataFix1122.stamp(fixer, kept);
        var done = new CompoundTag();
        done.put("legacy", kept.copy());
        DataFix1122.asOf(done, kept);
        assertFalse(done.getCompound("legacy").contains("ForgeDataVersion"));
        assertEquals(tile("lc_test:new"), DataFix1122.tile(fixer, done.getCompound("legacy"), done, REGISTERED));
    }

    @Test
    void whatIsSkippedIsSaidOnceForEachMod() {
        var fixer = fixer();
        assertEquals(java.util.List.of("lc_test", "lc_tool"), fixer.mcc$skippedUnstamped());
        assertEquals(java.util.List.of(), fixer.mcc$skippedUnstamped());
    }

    @Test
    void aStampedEntityIsFixedUnderItsLegacyIdAndKeepsItsOwn() {
        var saved = holder(1, 1);
        saved.putString("id", "lc_test:host");
        var old = saved.copy();
        var out = DataFix1122.entity(fixer(), saved, "lc_test:walker");
        assertEquals(1, out.getInt("runs"));
        assertEquals("lc_test:walker", out.getString("seen"));
        assertEquals("lc_test:host", out.getString("id"));
        assertEquals(old, saved);
    }

    @Test
    void anUnstampedEntityAndACurrentOneAreUntouched() {
        var saved = new CompoundTag();
        assertSame(saved, DataFix1122.entity(fixer(), saved, "lc_test:walker"));
        var current = holder(2, 1);
        assertSame(current, DataFix1122.entity(fixer(), current, "lc_test:walker"));
    }

    @Test
    void withoutModFixesNothingIsDone() {
        var fixer = new CompoundDataFixer();
        var saved = tile("minecraft:old");
        assertSame(saved, DataFix1122.tile(fixer, saved, new CompoundTag(), REGISTERED));
        assertSame(saved, DataFix1122.original(fixer, FixTypes.CHUNK, saved));
        var stamp = new CompoundTag();
        DataFix1122.stamp(fixer, stamp);
        assertTrue(stamp.isEmpty());
    }

    /** A fix that changes what it is given and then throws, for one tile only. */
    private static CompoundDataFixer throwing() {
        var fixer = new CompoundDataFixer();
        fixer.init("lc_bad", 1).registerFix(FixTypes.BLOCK_ENTITY, fix(1, c -> {
            c.setString("half", "done");
            c.removeTag("Items");
            if (c.getString("id").equals("lc_test:broken")) throw new IllegalStateException("test");
        }));
        fixer.init("lc_good", 1).registerFix(FixTypes.BLOCK_ENTITY, fix(1, c -> c.setString("good", "yes")));
        return fixer;
    }

    @Test
    void aThrowingFixKeepsTheDataAndTheOthersStillRun() {
        var tiles = new ListTag();
        tiles.add(tile("lc_test:broken"));
        tiles.add(tile("lc_test:fine"));
        var level = new CompoundTag();
        level.put("TileEntities", tiles);
        var chunk = new CompoundTag();
        chunk.put("Level", level);
        chunk.putInt("DataVersion", 1343);
        var old = chunk.copy();

        var out = DataFix1122.original(throwing(), FixTypes.CHUNK, chunk).getCompound("Level").getList("TileEntities", 10);

        assertEquals(old, chunk);
        var broken = out.getCompound(0);
        assertFalse(broken.contains("half"));
        assertEquals(40, wear(broken));
        assertEquals("yes", broken.getString("good"));
        var fine = out.getCompound(1);
        assertEquals("done", fine.getString("half"));
        assertEquals("yes", fine.getString("good"));
    }

    @Test
    void aThrowingWalkerKeepsTheDataAndTheOthersStillRun() {
        var fixer = fixer();
        fixer.registerVanillaWalker(FixTypes.BLOCK_ENTITY, (f, c, v) -> {
            c.setString("half", "done");
            throw new NullPointerException("test");
        });
        var saved = tile("lc_test:new");
        var wear = saved.getList("Items", 10).getCompound(0).getCompound("tag");
        wear.remove("Damage");
        wear.putInt("hammerDmg", 40);
        var old = saved.copy();
        var out = DataFix1122.tile(fixer, saved, holder(2, 0), REGISTERED);
        assertFalse(out.contains("half"));
        assertEquals(40, wear(out));
        assertEquals(old, saved);
    }

    @Test
    void ourOwnUnstampedWorldIsNotTouched() {
        var fixer = fixer();
        var root = new CompoundTag();
        var data = new CompoundTag();
        data.putInt("DataVersion", 3955);
        root.put("Data", data);
        OriginalIds.onLevelRead(root, java.nio.file.Path.of("level.dat"));
        try {
            var saved = tile("lc_test:new");
            // wear in the current format: the hammer fix would reset it to 0
            var out = DataFix1122.tile(fixer, saved, new CompoundTag(), REGISTERED);
            assertSame(saved, out);
            assertEquals(40, wear(out));
            var entity = new CompoundTag();
            entity.putInt("Health", 5);
            assertSame(entity, DataFix1122.entity(fixer, entity, "lc_test:cow"));
        } finally {
            OriginalIds.onServerStopped();
        }
    }

    @Test
    void anImportedWorldsDataRunsTheFixes() {
        var fixer = fixer();
        // behind in one mod only: with two behind, an item fix runs once per mod's walk, as in Forge
        var old = tile("lc_test:new");
        old.putInt("DataVersion", 1343);
        old.put("ForgeDataVersion", holder(2, 0).getCompound("ForgeDataVersion"));
        var wear = old.getList("Items", 10).getCompound(0).getCompound("tag");
        wear.remove("Damage");
        wear.putInt("hammerDmg", 40);
        assertEquals(40, wear(DataFix1122.original(fixer, FixTypes.BLOCK_ENTITY, old)));

        var renamed = tile("minecraft:old");
        renamed.putInt("DataVersion", 1343);
        renamed.put("ForgeDataVersion", holder(1, 1).getCompound("ForgeDataVersion"));
        var out = DataFix1122.original(fixer, FixTypes.BLOCK_ENTITY, renamed);
        assertEquals("lc_test:new", out.getString("id"));
        assertEquals(1, out.getInt("runs"));
    }

    @Test
    void aWorldThatCannotBeToldApartRunsNothing() {
        var fixer = fixer();
        OriginalIds.onLevelRead(new CompoundTag(), java.nio.file.Path.of("level.dat"));
        try {
            var saved = tile("minecraft:old");
            var copy = saved.copy();
            assertSame(saved, DataFix1122.tile(fixer, saved, holder(0, 0), REGISTERED));
            assertSame(saved, DataFix1122.tile(fixer, saved, new CompoundTag(), REGISTERED));
            assertEquals(copy, saved);
            var entity = holder(0, 0);
            assertSame(entity, DataFix1122.entity(fixer, entity, "lc_test:cow"));
        } finally {
            OriginalIds.onServerStopped();
        }
    }

    @Test
    void aThrowingFixLeavesStampedDataAsItWas() {
        var fixer = fixer();
        fixer.init("lc_broken", 1).registerFix(FixTypes.BLOCK_ENTITY, fix(1, c -> {
            c.setString("id", "lc_broken:half");
            c.removeTag("Items");
            throw new IllegalStateException("test");
        }));
        var saved = tile("lc_test:new");
        var copy = saved.copy();
        var holder = holder(2, 1);
        assertEquals(copy, DataFix1122.tile(fixer, saved, holder, REGISTERED));
        assertEquals(copy, saved);
    }

    @Test
    void levelDatIsStampedInDataAndOnlyWhenTheModernGameMadeIt() {
        var fixer = fixer();
        for (int version : new int[] {3955, 1343}) {
            var root = new CompoundTag();
            var data = new CompoundTag();
            data.putInt("DataVersion", version);
            root.put("Data", data);
            DataFix1122.stampLevel(fixer, root);
            assertFalse(root.contains("ForgeDataVersion"));
            assertEquals(version == 3955, data.contains("ForgeDataVersion"));
            if (version != 3955) continue;
            var versions = data.getCompound("ForgeDataVersion");
            assertEquals(1343, versions.getInt("minecraft"));
            assertEquals(2, versions.getInt("lc_test"));
        }
    }
}
