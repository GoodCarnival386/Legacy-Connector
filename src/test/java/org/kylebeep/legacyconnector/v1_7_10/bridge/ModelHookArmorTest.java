package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Armor 1.7.10 did not have must not switch off what a coremod's model hook does for a player in vanilla armor (#103). */
class ModelHookArmorTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1710Test.bootstrap();
    }

    private static Item seenInHook(net.minecraft.world.item.Item worn, int slot) {
        ItemStack stack = ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(worn));
        Item[] seen = new Item[1];
        ModelHookArmor.during(() -> seen[0] = ModelHookArmor.seen(stack, slot).getItem());
        assertSame(stack, ModelHookArmor.seen(stack, slot), "outside a hook the worn piece is itself");
        return seen[0];
    }

    @Test
    void aLaterPieceReadsAsTheDiamondOneOfItsSlot() {
        assertSame(Items.diamond_boots, seenInHook(net.minecraft.world.item.Items.NETHERITE_BOOTS, 0));
        assertSame(Items.diamond_leggings, seenInHook(net.minecraft.world.item.Items.NETHERITE_LEGGINGS, 1));
        assertSame(Items.diamond_chestplate, seenInHook(net.minecraft.world.item.Items.NETHERITE_CHESTPLATE, 2));
        assertSame(Items.diamond_chestplate, seenInHook(net.minecraft.world.item.Items.ELYTRA, 2));
        assertSame(Items.diamond_helmet, seenInHook(net.minecraft.world.item.Items.TURTLE_HELMET, 3));
    }

    @Test
    void aPieceOf1710StaysItself() {
        assertSame(Items.iron_chestplate, seenInHook(net.minecraft.world.item.Items.IRON_CHESTPLATE, 2));
        assertSame(Items.leather_boots, seenInHook(net.minecraft.world.item.Items.LEATHER_BOOTS, 0));
        ModelHookArmor.during(() -> assertNull(ModelHookArmor.seen(null, 2)));
    }

    @Test
    void anotherThreadSeesTheRealPiece() throws Exception {
        ItemStack worn = ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_CHESTPLATE));
        boolean[] same = new boolean[1];
        ModelHookArmor.during(() -> {
            Thread server = new Thread(() -> same[0] = ModelHookArmor.seen(worn, 2) == worn);
            server.start();
            try {
                server.join();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        });
        assertTrue(same[0]);
    }

    @Test
    void theHooksThatPoseOrDrawThePlayerAreTheOnesThatAsk() throws Exception {
        String source = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/java/org/kylebeep/legacyconnector/v1_7_10/bridge/CoremodSites.java"));
        for (String site : new String[] {"RENDER_PRE", "RENDER_POST", "RENDER_POSED", "ANGLES_PRE", "ANGLES_POST",
                "FIRST_PERSON_ARM", "FIRST_PERSON_ARM_DRAWS", "FIRST_PERSON_ARM_END", "FIRST_PERSON_ARM_START"}) {
            int at = source.indexOf("Site " + site + " = ");
            assertTrue(source.substring(at, source.indexOf(";\n", at) < 0 ? source.indexOf(";\r\n", at) : source.indexOf(";\n", at)).endsWith(".ofModel()"), site);
        }
    }
}
