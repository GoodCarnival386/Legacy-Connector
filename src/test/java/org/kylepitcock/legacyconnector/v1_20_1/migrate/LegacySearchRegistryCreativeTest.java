package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_18_2.client.ReloadableIdSearchTree1182;

/**
 * The creative search trees as 1.16 to 1.18.2 gave them out: mods cast {@code getSearchTree(CREATIVE_NAMES)} to {@code ReloadableIdSearchTree} and add
 * stacks to it (Pixelmon 9's poke balls and cards; the cast failed on the game's own tree and the client dropped the connection).
 */
class LegacySearchRegistryCreativeTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        MigrateContextResetTest.bootstrapMinecraft();
    }

    @Test
    void theCreativeTreeTakesStacksAndFindsThemAfterARefresh() {
        var tree = LegacySearchRegistry.getSearchTree(null, LegacySearchRegistry.CREATIVE_NAMES);
        ReloadableIdSearchTree1182<ItemStack> own = assertInstanceOf(ReloadableIdSearchTree1182.class, tree);
        assertSame(tree, LegacySearchRegistry.getSearchTree(null, LegacySearchRegistry.CREATIVE_NAMES), "one tree per key");
        ItemStack gear = new ItemStack(Items.NETHER_STAR);
        own.add(gear);
        own.refresh();
        List<ItemStack> found = own.search("nether_st");
        assertEquals(1, found.size());
        assertSame(gear, found.get(0));
    }
}
