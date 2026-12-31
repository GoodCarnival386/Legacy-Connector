package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge item methods 1.21.1 lacks, found by their signature on a hosted item: the per-slot inventory tick and the default tooltip hide flags. */
class ForgeItemMethods1201Test {
    private static Item both, worn;

    public static class BothTicks extends Item {
        static int slot = -1;
        static int armorTicks;

        BothTicks() {
            super(new Properties());
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {}

        public void onInventoryTick(ItemStack stack, Level level, Player player, int slot, int selected) {
            BothTicks.slot = slot;
        }

        static ItemStack worn;

        public void onArmorTick(ItemStack stack, Level level, Player player) {
            armorTicks++;
            worn = stack;
        }

        public int getDefaultTooltipHideFlags(ItemStack stack) {
            return 2 | 4;
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (BuiltInRegistries.ITEM instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        MigrateContext.remember(net.minecraft.core.HolderLookup.Provider.create(java.util.stream.Stream.of(BuiltInRegistries.ITEM.asLookup(),
                BuiltInRegistries.DATA_COMPONENT_TYPE.asLookup())));
        ShareTags1201.hosted = c -> c == BothTicks.class || c == WornOnly.class;
        both = Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("itemmethods", "both"), new BothTicks());
        worn = Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("itemmethods", "worn"), new WornOnly());
    }

    public static class WornOnly extends Item {
        static int ticks;

        WornOnly() {
            super(new Properties());
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {}

        public void onArmorTick(ItemStack stack, Level level, Player player) {
            ticks++;
        }
    }

    /** Forge's armour tick: once a tick for a worn piece, also of a class with an inventoryTick of its own, and not for a carried one. */
    @Test
    void wornPiecesGetTheirArmourTick() throws ReflectiveOperationException {
        GameForTests.living();
        BothTicks.armorTicks = 0; // another test asks for it too
        var player = org.kylebeep.legacyconnector.AServerPlayer.source(org.kylebeep.legacyconnector.BlocksLevel.of(java.util.Map.of()));
        player.getInventory().setItem(4, new ItemStack(worn));
        player.getInventory().setItem(40, new ItemStack(worn));
        InventoryTicks1201.tick(player);
        assertEquals(0, WornOnly.ticks);
        for (int slot = 36; slot < 40; slot++) player.getInventory().setItem(slot, new ItemStack(worn));
        InventoryTicks1201.tick(player);
        assertEquals(4, WornOnly.ticks);
        // an own onInventoryTick took the place of Forge's default, which asked onArmorTick; its super call is that default
        player.getInventory().setItem(38, new ItemStack(both));
        InventoryTicks1201.tick(player);
        assertEquals(7, WornOnly.ticks);
        assertEquals(0, BothTicks.armorTicks);
        InventoryTicks1201.superOnInventoryTick(both, player.getInventory().getItem(38), player.level(), player, 38, 0);
        assertEquals(1, BothTicks.armorTicks);
        InventoryTicks1201.superOnInventoryTick(both, player.getInventory().getItem(38), player.level(), player, 3, 0);
        assertEquals(1, BothTicks.armorTicks);
        InventoryTicks1201.onArmorTick(new ItemStack(worn), player.level(), player);
        assertEquals(8, WornOnly.ticks);
    }

    @Test
    void anItemThatTicksBothWaysHasItsSlotTick() {
        InventoryTicks1201.onInventoryTick(both, new ItemStack(both), null, null, 40, 0);
        assertEquals(40, BothTicks.slot);
        InventoryTicks1201.onInventoryTick(net.minecraft.world.item.Items.STICK, ItemStack.EMPTY, null, null, 1, 0);
        assertEquals(40, BothTicks.slot);
    }

    /** A mod ticks what it found in a slot of its own (a jetpack in a Curios slot). */
    @Test
    void anArmorTickAModAsksForRunsTheItemsOwn() {
        ItemStack stack = new ItemStack(both);
        InventoryTicks1201.onArmorTick(stack, null, null);
        org.junit.jupiter.api.Assertions.assertSame(stack, BothTicks.worn);
        ItemStack other = new ItemStack(both);
        InventoryTicks1201.onArmorTick(both, other, null, null);
        org.junit.jupiter.api.Assertions.assertSame(other, BothTicks.worn);
        InventoryTicks1201.onArmorTick(new ItemStack(net.minecraft.world.item.Items.IRON_HELMET), null, null);
        InventoryTicks1201.superOnArmorTick(both, stack, null, null); // super.onArmorTick
        org.junit.jupiter.api.Assertions.assertSame(other, BothTicks.worn);
    }

    @Test
    void theDefaultHidesItsPartsUntilTheStackHasItsOwnFlags() {
        ItemStack stack = new ItemStack(both);
        assertTrue(TooltipHideFlags1201.hides(stack, TooltipHideFlags1201.MODIFIERS));
        assertTrue(TooltipHideFlags1201.hides(stack, DataComponents.UNBREAKABLE));
        assertFalse(TooltipHideFlags1201.hides(stack, DataComponents.ENCHANTMENTS));
        CompoundTag own = new CompoundTag();
        own.putInt("HideFlags", 1);
        ItemStackNbt.setTag(stack, own);
        assertFalse(TooltipHideFlags1201.hides(stack, TooltipHideFlags1201.MODIFIERS));
        assertFalse(TooltipHideFlags1201.hides(new ItemStack(net.minecraft.world.item.Items.STICK), TooltipHideFlags1201.MODIFIERS));
    }
}
