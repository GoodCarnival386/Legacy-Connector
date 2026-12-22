package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod's tag key that is a component of its native build now, both ways (the game's own components stand in for the mod's). */
class ModTagKeys1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModTagKeys.add("lctest:sound", "minecraft:note_block_sound", ModTagKeys.Form.SAME);
        ModTagKeys.add("lctest:rarity", "minecraft:rarity", ModTagKeys.Form.UPPER);
        ModTagKeys.add("lctest:flag", "minecraft:fire_resistant", ModTagKeys.Form.FLAG);
        ModTagKeys.addEarlier("LCTest_Tool", "minecraft:tool", "Damage", "damage_per_block");
        ModTagKeys.add("lctest:absent", "lctest:no_such_component", ModTagKeys.Form.SAME);
    }

    private static ItemStack stack() {
        return new ItemStack(Items.STICK);
    }

    @Test
    void whatTheModWritesReachesTheComponent() {
        ItemStack stack = stack();
        CompoundTag tag = ItemStackNbt.getOrCreateTag(stack);
        tag.putString("lctest:sound", "a:b");
        tag.putString("lctest:rarity", "EPIC");
        tag.putBoolean("lctest:flag", true);
        assertEquals(ResourceLocation.parse("a:b"), stack.get(DataComponents.NOTE_BLOCK_SOUND));
        assertEquals(Rarity.EPIC, stack.get(DataComponents.RARITY));
        assertEquals(Unit.INSTANCE, stack.get(DataComponents.FIRE_RESISTANT));
        tag.remove("lctest:sound");
        assertNull(stack.get(DataComponents.NOTE_BLOCK_SOUND));
    }

    @Test
    void whatTheNativeModStoredIsInTheTag() {
        ItemStack stack = stack();
        assertFalse(ItemStackNbt.getOrCreateTag(stack).contains("lctest:sound"));
        stack.set(DataComponents.NOTE_BLOCK_SOUND, ResourceLocation.parse("c:d"));
        stack.set(DataComponents.RARITY, Rarity.RARE);
        stack.set(DataComponents.FIRE_RESISTANT, Unit.INSTANCE);
        CompoundTag tag = ItemStackNbt.getOrCreateTag(stack);
        assertEquals("c:d", tag.getString("lctest:sound"));
        assertEquals("RARE", tag.getString("lctest:rarity"));
        assertTrue(tag.getBoolean("lctest:flag"));
        assertTrue(tag.getAllKeys().contains("lctest:sound"));
    }

    @Test
    void anEarlierNameIsOnlyWritten() throws Exception {
        ItemStack stack = stack();
        ItemStackNbt.setTag(stack, TagParser.parseTag("{LCTest_Tool:{rules:[],Damage:3},mine:1b}"));
        assertEquals(3, stack.get(DataComponents.TOOL).damagePerBlock());
        CompoundTag tag = ItemStackNbt.getOrCreateTag(stack);
        assertFalse(tag.contains("LCTest_Tool"));
        assertEquals(1, tag.getByte("mine"));
    }

    @Test
    void aValueTheComponentCannotTakeAndAKeyWithoutOneStayInTheTag() {
        ItemStack stack = stack();
        CompoundTag tag = ItemStackNbt.getOrCreateTag(stack);
        tag.putString("lctest:sound", "NOT AN ID");
        tag.putInt("lctest:absent", 4);
        assertNull(stack.get(DataComponents.NOTE_BLOCK_SOUND));
        assertEquals("NOT AN ID", tag.getString("lctest:sound"));
        assertEquals(4, ItemStackNbt.getOrCreateTag(stack).getInt("lctest:absent"));
    }
}
