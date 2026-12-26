package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Dynamic;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A world of the original game is told apart, and its owner asked before it is rewritten. */
class OriginalWorldTest {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static ListTag names(String... keys) {
        ListTag list = new ListTag();
        for (String key : keys) {
            CompoundTag e = new CompoundTag();
            e.putString("K", key);
            e.putInt("V", 1000 + list.size());
            list.add(e);
        }
        return list;
    }

    private static CompoundTag world(CompoundTag fml, Integer dataVersion) {
        CompoundTag root = new CompoundTag();
        CompoundTag data = new CompoundTag();
        if (dataVersion != null) data.putInt("DataVersion", dataVersion);
        root.put("Data", data);
        if (fml != null) root.put("FML", fml);
        return root;
    }

    @Test
    void theOldTablesNameTheMods() {
        CompoundTag seven = new CompoundTag();
        seven.put("ItemData", names("\u0001minecraft:stone", "\u0001somemod:ore", "\u0002somemod:ingot", "\u0002forge:bucket"));
        assertEquals(Map.of("somemod", 2), OriginalWorld.contentByMod(world(seven, null)));

        CompoundTag ids = new CompoundTag();
        ids.put("ids", names("other:machine", "minecraft:dirt"));
        CompoundTag registries = new CompoundTag();
        registries.put("minecraft:blocks", ids);
        CompoundTag twelve = new CompoundTag();
        twelve.put("Registries", registries);
        assertEquals(Map.of("other", 1), OriginalWorld.contentByMod(world(twelve, 1343)));

        assertTrue(OriginalWorld.contentByMod(world(seven, 3955)).isEmpty(), "a world already rewritten");
        assertTrue(OriginalWorld.contentByMod(world(null, null)).isEmpty(), "a vanilla world");
    }

    @Test
    void theQuestionSaysWhatIsLost() {
        CompoundTag fml = new CompoundTag();
        fml.put("ItemData", names("\u0001somemod:ore"));
        WorldQuestion.begin();
        OriginalWorld.onLevelRead(world(fml, null));
        WorldQuestion q = WorldQuestion.take();
        assertNotNull(q);
        String text = q.message(true).getString();
        assertTrue(text.contains("cannot convert"), text);
        assertTrue(text.contains("somemod (1)"), text);
        assertTrue(text.contains("backup"), text);
        assertNull(q.next());
        WorldQuestion.begin();
        OriginalWorld.onLevelRead(world(null, null));
        assertNull(WorldQuestion.take());
    }

    /** Why the question is needed: what the game's own upgrade does with a mod's item that 1.7.10 saved by number. */
    @Test
    void theUpgradeDropsAModsNumberedItem() {
        CompoundTag stack = new CompoundTag();
        stack.putShort("id", (short) 4500);
        stack.putByte("Count", (byte) 3);
        stack.putShort("Damage", (short) 0);
        var fixed = DataFixers.getDataFixer().update(References.ITEM_STACK, new Dynamic<>(NbtOps.INSTANCE, (Tag) stack), 99,
                net.minecraft.SharedConstants.getCurrentVersion().getDataVersion().getVersion()).getValue();
        assertEquals("minecraft:air", ((CompoundTag) fixed).getString("id"), fixed.toString());

        stack.putString("id", "somemod:ingot"); // 1.12.2 saved names
        var named = DataFixers.getDataFixer().update(References.ITEM_STACK, new Dynamic<>(NbtOps.INSTANCE, (Tag) stack), 1343,
                net.minecraft.SharedConstants.getCurrentVersion().getDataVersion().getVersion()).getValue();
        assertEquals("somemod:ingot", ((CompoundTag) named).getString("id"), named.toString());
    }
}
