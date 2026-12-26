package legacyconnector.v1_12_2.net.minecraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityDragon;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityWither;
import legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** Answers of 1.12.2's classes that ignored what they were asked with, as read from the bytecode of the game with Forge's patches. */
class Answers1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static InventoryPlayer inventory() {
        var inventory = new InventoryPlayer(null);
        ItemStack marked = new ItemStack(Items.APPLE, 5);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("mark", 1);
        tag.setInteger("other", 2);
        marked.setTagCompound(tag);
        inventory.setInventorySlotContents(0, marked);
        inventory.setInventorySlotContents(1, new ItemStack(Items.APPLE, 7));
        return inventory;
    }

    @Test
    void aCountOfNothingOnlyCounts() {
        var inventory = inventory();
        assertEquals(12, inventory.clearMatchingItems(Items.APPLE, -1, 0, null));
        assertEquals(5, inventory.getStackInSlot(0).getCount());
        assertEquals(7, inventory.getStackInSlot(1).getCount());
    }

    @Test
    void theTagChoosesTheStacks() {
        var inventory = inventory();
        NBTTagCompound wanted = new NBTTagCompound();
        wanted.setInteger("mark", 1);
        assertEquals(5, inventory.clearMatchingItems(Items.APPLE, -1, -1, wanted));
        assertTrue(inventory.getStackInSlot(0).isEmpty());
        assertEquals(3, inventory.clearMatchingItems(null, -1, 3, null));
        assertEquals(4, inventory.getStackInSlot(1).getCount());
    }

    @Test
    void onlyTheDragonAndTheWitherAreRefusedABlock() throws Exception {
        var bind = net.minecraft.core.Holder.Reference.class.getDeclaredMethod("bindTags", java.util.Collection.class);
        bind.setAccessible(true);
        var holder = Blocks.OBSIDIAN.builtInRegistryHolder();
        var before = holder.tags().toList();
        bind.invoke(holder, List.of(BlockTags.DRAGON_IMMUNE));
        try {
            var obsidian = legacyconnector.v1_12_2.net.minecraft.init.Blocks.OBSIDIAN;
            Entity dragon = Allocated.of(EntityDragon.class), wither = Allocated.of(EntityWither.class);
            assertFalse(obsidian.canEntityDestroy(null, null, null, dragon));
            assertTrue(obsidian.canEntityDestroy(null, null, null, wither));
            assertTrue(obsidian.canEntityDestroy(null, null, null, null));
        } finally {
            bind.invoke(holder, before);
        }
    }

    public static class Hunter extends EntityLiving {
        private Hunter() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public EntityLivingBase getAttackTarget() {
            return this;
        }

        @Override
        public float getHealth() {
            return 20.0F;
        }
    }

    @Test
    void aMobAfterItsTargetTakesADeeperDrop() throws ReflectiveOperationException {
        assertEquals(12, Allocated.of(Hunter.class).getMaxFallHeight()); // 20 - 6.6, less 4 on normal difficulty, and 3
    }

    @Test
    void someCommandsAreEveryones() {
        for (String name : new String[] {"tell", "help", "me", "trigger"}) assertTrue(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP.mcc$everyonesCommand(name, true), name);
        assertTrue(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP.mcc$everyonesCommand("seed", false));
        assertFalse(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP.mcc$everyonesCommand("seed", true));
        assertFalse(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP.mcc$everyonesCommand("give", false));
    }

    /** Forge wrote type names in capitals, and gave a biome every type that counts its own among the narrower ones. */
    @Test
    void anOceanIsWaterInAnyCase() {
        var water = legacyconnector.v1_12_2.net.minecraftforge.common.BiomeDictionary.Type.WATER;
        org.junit.jupiter.api.Assertions.assertSame(water, legacyconnector.v1_12_2.net.minecraftforge.common.BiomeDictionary.Type.getType("water"));
        var ocean = legacyconnector.v1_12_2.net.minecraft.init.Biomes.OCEAN;
        assertTrue(legacyconnector.v1_12_2.net.minecraftforge.common.BiomeDictionary.hasType(ocean, water));
        assertFalse(legacyconnector.v1_12_2.net.minecraftforge.common.BiomeDictionary.hasType(legacyconnector.v1_12_2.net.minecraft.init.Biomes.PLAINS, water));
    }

    @Test
    void anItemsPropertiesAreItsAnimationsParameters() throws ReflectiveOperationException {
        var item = new legacyconnector.v1_12_2.net.minecraft.item.Item();
        assertTrue(item.getAnimationParameters(null, null, null).isEmpty());
        item.addPropertyOverride(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("test", "pull"), (stack, world, entity) -> 0.5F);
        assertEquals(0.5F, item.getAnimationParameters(null, null, null).get("test:pull").apply(3.0F));
    }

    @Test
    void aListOptionKeepsItsLimits() {
        var config = new legacyconnector.v1_12_2.net.minecraftforge.common.config.Configuration();
        var pattern = java.util.regex.Pattern.compile("[a-z]+");
        var list = config.get("general", "names", new String[] {"a", "b"}, "", true, 2, pattern);
        assertTrue(list.isListLengthFixed());
        assertEquals(2, list.getMaxListLength());
        org.junit.jupiter.api.Assertions.assertSame(pattern, list.getValidationPattern());
        org.junit.jupiter.api.Assertions.assertSame(pattern, config.get("general", "name", "a", "", pattern).getValidationPattern());
    }
}
