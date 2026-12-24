package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParseException;
import com.mojang.brigadier.StringReader;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_17_1.migrate.NamedTag1171;
import org.kylebeep.legacyconnector.v1_17_1.migrate.Tags1171;
import org.kylebeep.legacyconnector.v1_19_2.migrate.ClientMisc1192;

class GameMembers1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void statTypesHaveTheirKey() {
        assertEquals("stat_type.minecraft.mined", GameMembers1201.statTypeKey(Stats.BLOCK_MINED));
    }

    @Test
    void aComponentIsReadFromTheRestOfACommand() {
        StringReader in = new StringReader("say {\"text\":\"hi\"} more");
        in.setCursor(4);
        assertEquals("hi", GameMembers1201.componentFromJson(in).getString());
        assertEquals("say {\"text\":\"hi\"} ".length(), in.getCursor());   // one past the value, as 1.17.1 to 1.20.1 left it
        StringReader bad = new StringReader("{text:1}");   // strict: a name needs its quotes
        assertThrows(JsonParseException.class, () -> GameMembers1201.componentFromJson(bad));
        assertEquals(0, bad.getCursor());
    }

    @Test
    void diggersNameTheTagTheyMine() {
        assertSame(BlockTags.MINEABLE_WITH_PICKAXE, GameMembers1201.diggerBlocks((DiggerItem) Items.IRON_PICKAXE));
        assertSame(NamedTag1171.<Block>of(BlockTags.MINEABLE_WITH_SHOVEL), Tags1171.diggerBlocks((DiggerItem) Items.WOODEN_SHOVEL));
    }

    @Test
    void onlyTheBodySlotAsksTheHorse() {
        LegacyHorseArmor1201 bare = () -> false;
        assertFalse(GameMembers1201.canUseSlot(bare, EquipmentSlot.BODY));
        assertTrue(GameMembers1201.canUseSlot(bare, EquipmentSlot.HEAD));
        assertTrue(GameMembers1201.canUseSlot((LegacyHorseArmor1201) () -> true, EquipmentSlot.BODY));
    }

    @Test
    void aLanguageAModMadeKeepsItsCode() {
        LanguageInfo one = ClientMisc1192.newLanguage("zh_tw", "", "", false), other = ClientMisc1192.newLanguage("ja_jp", "", "", false);
        assertEquals(one, other);
        assertEquals("zh_tw", ClientMisc1192.getCode(one));
        assertEquals("ja_jp", ClientMisc1192.getCode(other));
        assertEquals(java.util.Locale.of("zh", "tw"), ClientMisc1192.javaLocale(one));
    }
}
