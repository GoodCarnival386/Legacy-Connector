package org.kylebeep.legacyconnector.loader.mapping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.Mcp1165Names;

/** The 1.13.2 names joined through 1.14.4 ({@link SrgJoin1132}): each kind of evidence on small inputs, then known names of the built tables. */
class SrgJoin1132Test {
    private static SrgJoin1132.Tsrg tsrg(String... lines) {
        return new SrgJoin1132.Tsrg(List.of(lines));
    }

    @Test
    void idsBeatNames() {
        // 1.13's Potion is 1.14's Effect, and 1.14 has another class named Potion
        var a = tsrg("a p/Potion", "\tb field_1_a", "\tc ()V func_2_b", "d p/PotionType", "\te field_3_c");
        var b = tsrg("x p/Effect", "\ty field_1_a", "\tz ()V func_2_b", "w p/Potion", "\tv field_3_c");
        assertEquals(Map.of("p/Potion", "p/Effect", "p/PotionType", "p/Potion"), SrgJoin1132.pairClasses(a, b, Map.of()));
    }

    @Test
    void descriptorsEnumsAndStyle() {
        var a = tsrg("a u/EnumHand", "\ta MAIN", "\tb OFF", "b w/World", "\tm (La;)V func_1_a", "c e/EntityCow", "d r/EnumShape", "\ta CROSS", "\tb STEM", "e s/SPacketHeld");
        var b = tsrg("q u/Hand", "\ta MAIN", "\tb OFF", "r w/World", "\tm (Lq;)V func_1_a", "s e/CowEntity", "t r/Shape", "\ta CROSS", "\tb STEM", "u s/SHeldPacket");
        assertEquals(Map.of("u/EnumHand", "u/Hand", "w/World", "w/World", "e/EntityCow", "e/CowEntity", "r/EnumShape", "r/Shape", "s/SPacketHeld", "s/SHeldPacket"),
                SrgJoin1132.pairClasses(a, b, Map.of()));
    }

    @Test
    void handRowsWinAndInnerClassesFollow() {
        var a = tsrg("a g/GuiList", "b g/GuiList$Entry", "c g/Lost");
        var b = tsrg("x g/widget/AbstractList", "y g/widget/AbstractList$Entry");
        var pairs = SrgJoin1132.pairClasses(a, b, Map.of("g/GuiList", "g/widget/AbstractList"));
        assertEquals(Map.of("g/GuiList", "g/widget/AbstractList", "g/GuiList$Entry", "g/widget/AbstractList$Entry"), pairs);
    }

    /** 1.14 moved the class to another package, and the row that named the old one paired nothing without a word. */
    @Test
    void aHandRowThatNamesNoClassIsReported() {
        var a = tsrg("a l/functions/LootFunction");
        var b = tsrg("x l/LootFunction", "y l/functions/ILootFunction");
        assertEquals(List.of("l/functions/LootFunction -> l/functions/LootFunction"), SrgJoin1132.deadRows(a, b, Map.of("l/functions/LootFunction", "l/functions/LootFunction")));
        assertEquals(List.of(), SrgJoin1132.deadRows(a, b, Map.of("l/functions/LootFunction", "l/LootFunction")));
    }

    /** Two rows for one class: the last one won, and nobody saw which. */
    @Test
    void aKeyThatStandsTwiceIsReported() {
        assertEquals(List.of("l/A"), SrgJoin1132.doubleRows(List.of("# l/A\tx", "l/A\tl/B", "l/A$C\tl/B$C", "", "l/A\tl/D")));
        assertEquals(List.of(), SrgJoin1132.doubleRows(List.of("l/A\tl/B", "l/C\tl/B")));
    }

    @Test
    void aMemberWithoutCounterpartGetsNoRow() {
        var a = tsrg("a p/A", "\tb field_1_a", "\tc ()V func_2_b", "\td ()V func_3_c", "\te ()V func_4_d");
        var b = tsrg("x p/A", "\ty field_1_a", "\tz ()V func_4_d");
        var t = SrgJoin1132.join(a, b, Map.of("p/A", "q/B"), Map.of("field_1_a", "size", "func_4_d", "tick"), Map.of(), Map.of("func_2_b", "stop", "func_4_d", "wrong"));
        assertEquals(Map.of("p/A", "q/B"), t.classes());
        assertEquals(Map.of("field_1_a", "size", "func_2_b", "stop", "func_4_d", "tick"), t.members());
    }

    /** 1.13.2's buried treasure and 1.14.4's end city share an id: a mod that asked for the one got the other. */
    @Test
    void aHandRowNamesAnIdThatChangedItsMeaning() {
        var a = tsrg("a p/A", "\tb field_1_a", "\tc field_2_b");
        var b = tsrg("x p/A", "\ty field_1_a", "\tz field_2_b");
        var t = SrgJoin1132.join(a, b, Map.of(), Map.of("field_1_a", "END_CITY", "field_2_b", "IGLOO"), Map.of(), Map.of("field_1_a", "!BURIED_TREASURE", "field_2_b", "wrong"));
        assertEquals(Map.of("field_1_a", "BURIED_TREASURE", "field_2_b", "IGLOO"), t.members());
    }

    /** Known names of the generated tables (build output of :loader:genSrgMojang1132). */
    @Test
    void knownNames() {
        Mcp1165Names n = Mcp1165Names.get("1.13.2");
        assertTrue(n.available(), "no 1.13.2 name tables in this build");
        for (String[] r : new String[][] {
                {"net.minecraft.entity.player.EntityPlayer", "net.minecraft.world.entity.player.Player"}, {"net.minecraft.potion.Potion", "net.minecraft.world.effect.MobEffect"},
                {"net.minecraft.potion.PotionType", "net.minecraft.world.item.alchemy.Potion"}, {"net.minecraft.util.EnumHand", "net.minecraft.world.InteractionHand"},
                {"net.minecraft.client.gui.GuiScreen", "net.minecraft.client.gui.screens.Screen"}, {"net.minecraft.init.Blocks", "net.minecraft.world.level.block.Blocks"},
                {"net.minecraft.nbt.NBTTagCompound", "net.minecraft.nbt.CompoundTag"}, {"net.minecraft.client.renderer.GlStateManager", "com.mojang.blaze3d.platform.GlStateManager"},
                {"net.minecraft.block.state.BlockFaceShape", "net.minecraft.block.state.BlockFaceShape"}, {"func_73866_w_", "init"}, {"func_179094_E", "pushMatrix"}}) {
            assertEquals(r[1], n.renameString(r[0]), r[0]);
        }
        for (String[] r : new String[][] {{"field_202338_p", "END_CITY"}, {"field_204292_r", "BURIED_TREASURE"}, {"field_202345_w", "DARK_OAK_TREE"}, {"field_202287_ag", "NETHER_SPRING"}}) {
            assertEquals(r[1], n.memberName(r[0]), r[0]);
        }
        assertEquals("END_CITY", Mcp1165Names.get("1.14.4").memberName("field_204292_r"), "1.14.4 mods keep the name of their own version");
        assertNull(n.memberName("func_199769_a"), "getItemDropped has no counterpart: the stage's rows are keyed by the id");
        assertFalse(SrgMojangTable.loadChain("1.13.2").isEmpty());
    }
}
