package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;
import legacyconnector.vb1_7_3.net.minecraft.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod's item at the number of one of Beta's own: the vanilla item made again, or another item that took the number. */
class VanillaItemNumbersB173Test {
    @BeforeAll static void bootstrap() throws Exception {NativeStackComponentsB173Test.bootstrap();}

    private static final class ModItem extends Item {
        ModItem(int id, String name) {super(id); if (name != null) setTranslationKey(name);}
    }

    private static void with(int id, String name, java.util.function.Consumer<Item> check) {
        Item before = Item.ITEMS[id];
        Item item = new ModItem(id - 256, name);
        try {
            check.accept(item);
        } finally {
            item.mcc$owner = null;
            item.mcc$modern = null;
            Item.ITEMS[id] = before;
            StacksB173.invalidateReverse();
        }
    }

    @Test void onlyAnItemWithTheVanillaNameIsTheVanillaItemMadeAgain() {
        with(278, "pickaxeDiamond", item -> assertTrue(VanillaB173.replacesItem(item), "made again under its name"));
        with(258, "hatchetIron", item -> assertTrue(VanillaB173.replacesItem(item), "Beta called an axe hatchet"));
        with(278, null, item -> assertTrue(VanillaB173.replacesItem(item), "nothing tells it apart"));
        with(2257, "record", item -> assertTrue(VanillaB173.replacesItem(item)));
        with(2257, "someHelmet", item -> assertFalse(VanillaB173.replacesItem(item), "id 2001 of a mod whose ids start at 2000"));
        with(5000, "someItem", item -> assertFalse(VanillaB173.replacesItem(item)));
    }

    @Test void theNumberMeansTheModsItemAndTheVanillaOneIsCarriedLikeOneBetaDidNotKnow() {
        assertEquals(2257, StacksB173.toLegacy(new ItemStack(Items.MUSIC_DISC_CAT)).itemId);
        with(2257, "someHelmet", item -> {
            item.mcc$owner = "a mod";
            item.mcc$modern = Items.NETHERITE_HELMET; // stands for the item the layer registers for it
            StacksB173.invalidateReverse();
            assertSame(Items.NETHERITE_HELMET, StacksB173.modernItem(2257, 0));
            assertEquals(2257, StacksB173.toLegacy(new ItemStack(Items.NETHERITE_HELMET)).itemId);
            var disc = StacksB173.toLegacy(new ItemStack(Items.MUSIC_DISC_CAT));
            assertEquals(NativeStackItemB173.ID, disc.itemId);
            assertSame(Items.MUSIC_DISC_CAT, StacksB173.toModern(disc).getItem());
            assertEquals(2256, StacksB173.toLegacy(new ItemStack(Items.MUSIC_DISC_13)).itemId);
        });
        assertEquals(2257, StacksB173.toLegacy(new ItemStack(Items.MUSIC_DISC_CAT)).itemId);
    }
}
