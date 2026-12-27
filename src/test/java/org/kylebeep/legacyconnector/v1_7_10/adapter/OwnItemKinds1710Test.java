package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockPistonExtension;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.PlayerCapabilities;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.item.EnumRarity;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemAppleGold;
import legacyconnector.v1_7_10.net.minecraft.item.ItemDye;
import legacyconnector.v1_7_10.net.minecraft.item.ItemEditableBook;
import legacyconnector.v1_7_10.net.minecraft.item.ItemFishFood;
import legacyconnector.v1_7_10.net.minecraft.item.ItemSkull;
import legacyconnector.v1_7_10.net.minecraft.item.ItemSnow;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.potion.Potion;
import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;
import testmod1710.Eater1710;
import testmod1710.GridWorld1710;

/** A mod's item (and piston head) that extends one of the game's keeps what 1.7.10's class did (values read from 1.7.10's bytecode). */
class OwnItemKinds1710Test {
    static class Apple extends ItemAppleGold {
        Apple() { super(4, 1.2F, false); }
        void eaten(ItemStack stack, World world, EntityPlayer player) { onFoodEaten(stack, world, player); }
    }

    static class Fish extends ItemFishFood {
        Fish(boolean cooked) { super(cooked); }
        void eaten(ItemStack stack, World world, EntityPlayer player) { onFoodEaten(stack, world, player); }
    }

    static class Paint extends ItemDye { }
    static class Tome extends ItemEditableBook { }
    static class Head extends ItemSkull { }

    static class Flakes extends ItemSnow {
        Flakes() { super(Blocks.snow_layer, Blocks.snow_layer); }
    }

    static class PistonHead extends BlockPistonExtension { }

    /** A player who may build. */
    public static class Builder extends Eater1710 {
        public Builder(World world) { super(world); }
        @Override public boolean canPlayerEdit(int x, int y, int z, int side, ItemStack stack) { return true; }
    }

    public static class Land extends GridWorld1710 {
        @Override public boolean isAirBlock(int x, int y, int z) { return getBlock(x, y, z) == Blocks.air; }
    }

    private static OpenItemRegistry items;
    private GridWorld1710 world;
    private Builder player;

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        items = OpenItemRegistry.open();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @AfterAll
    static void closeItems() throws Exception {
        if (items != null) items.restore();
    }

    @BeforeEach
    void place() throws ReflectiveOperationException {
        world = Allocated.of(Land.class).reset();
        player = Allocated.of(Builder.class);
        player.effects = new ArrayList<>();
        Allocated.set(player, EntityPlayer.class, "capabilities", new PlayerCapabilities());
    }

    /** The item with a modern item behind each of these damage values. */
    private static <T extends Item> T hosted(T item, int... damages) {
        for (int damage : damages) item.mcc$variants.put(damage, new LegacyItemAdapter(item, damage, new net.minecraft.world.item.Item.Properties()));
        return item;
    }

    private String effects() {
        var out = new ArrayList<String>();
        for (var e : player.effects) out.add(e.getPotionID() + "/" + e.getDuration() + "/" + e.getAmplifier());
        player.effects.clear();
        return String.join(" ", out);
    }

    @Test
    void goldenApple() {
        var apple = hosted(new Apple(), 0, 1);
        ItemStack plain = new ItemStack(apple, 1, 0), enchanted = new ItemStack(apple, 1, 1);
        assertFalse(apple.hasEffect(plain));
        assertTrue(apple.hasEffect(enchanted));
        assertSame(EnumRarity.rare, apple.getRarity(plain));
        assertSame(EnumRarity.epic, apple.getRarity(enchanted));
        assertTrue(LegacyItemBinding.of(apple).customRarity());
        assertFalse(LegacyItemBinding.of(apple).customName());
        apple.eaten(plain, world, player);
        assertEquals(Potion.absorption.id + "/2400/0", effects());
        apple.eaten(enchanted, world, player);
        assertEquals(Potion.absorption.id + "/2400/0 " + Potion.regeneration.id + "/600/4 " + Potion.resistance.id + "/6000/0 " + Potion.fireResistance.id + "/6000/0",
                effects());
        List<Object> list = new ArrayList<>();
        apple.getSubItems(apple, null, list);
        assertEquals(2, list.size());
    }

    @Test
    void fish() {
        var raw = hosted(new Fish(false), 0, 1, 2, 3);
        raw.setUnlocalizedName("catch");
        ItemStack puffer = new ItemStack(raw, 1, 3);
        assertEquals("item.catch.pufferfish.raw", raw.getUnlocalizedName(puffer));
        assertEquals("+0-1+2+3+13&4-4", raw.getPotionEffect(puffer));
        assertNull(raw.getPotionEffect(new ItemStack(raw, 1, 1)));
        raw.eaten(puffer, world, player);
        assertEquals(Potion.poison.id + "/1200/3 " + Potion.hunger.id + "/300/2 " + Potion.confusion.id + "/300/1", effects());
        raw.eaten(new ItemStack(raw, 1, 0), world, player);
        assertEquals("", effects());
        List<Object> list = new ArrayList<>();
        raw.getSubItems(raw, null, list);
        assertEquals(4, list.size());
        var cooked = hosted(new Fish(true), 0, 1);
        list.clear();
        cooked.getSubItems(cooked, null, list);
        assertEquals(2, list.size(), "clownfish and pufferfish are not cooked");
    }

    @Test
    void brownDyePlantsCocoaOnJungleWood() {
        var paint = hosted(new Paint(), 1, 3);
        paint.setUnlocalizedName("paint");
        ItemStack brown = new ItemStack(paint, 5, 3);
        assertEquals("item.paint.brown", paint.getUnlocalizedName(brown));
        world.setBlock(0, 64, 0, Blocks.log, 3, 2);
        assertFalse(paint.onItemUse(brown, player, world, 0, 64, 0, 1, 0, 0, 0), "not on its top");
        assertFalse(paint.onItemUse(new ItemStack(paint, 1, 1), player, world, 0, 64, 0, 4, 0, 0, 0), "red does nothing");
        assertTrue(paint.onItemUse(brown, player, world, 0, 64, 0, 4, 0, 0, 0));
        assertSame(Blocks.cocoa, world.getBlock(-1, 64, 0));
        assertEquals(4, brown.mcc$count());
        assertTrue(paint.onItemUse(brown, player, world, 0, 64, 0, 4, 0, 0, 0), "used up on the pod as well");
        assertEquals(4, brown.mcc$count());
        world.setBlock(0, 64, 0, Blocks.log, 2, 2);
        assertFalse(paint.onItemUse(brown, player, world, 0, 64, 0, 5, 0, 0, 0), "birch");
    }

    @Test
    void writtenBookAndHeadAreNamedByTheirData() {
        var tome = hosted(new Tome(), 0);
        ItemStack book = new ItemStack(tome, 1, 0);
        var tag = new NBTTagCompound();
        tag.setString("title", "Deeds");
        tag.setString("author", "Somebody");
        book.setTagCompound(tag);
        assertEquals("Deeds", tome.getItemStackDisplayName(book));
        assertTrue(LegacyItemBinding.of(tome).customName());
        assertTrue(tome.hasEffect(book));
        List<Object> lines = new ArrayList<>();
        tome.addInformation(book, null, lines, false);
        assertEquals(1, lines.size());
        assertTrue(((String) lines.get(0)).startsWith("\u00a77"));

        var head = hosted(new Head(), 0, 3);
        assertTrue(LegacyItemBinding.of(head).customName());
        List<Object> list = new ArrayList<>();
        head.getSubItems(head, null, list);
        assertEquals(5, list.size());
        assertFalse(head.onItemUse(new ItemStack(head, 1, 0), player, world, 0, 64, 0, 1, 0, 0, 0), "nothing to stand on");
        world.setBlock(0, 64, 0, Blocks.stone);
        assertFalse(head.onItemUse(new ItemStack(head, 1, 0), player, world, 0, 64, 0, 0, 0, 0, 0), "not under a block");
    }

    @Test
    void snowGrowsByOneLayer() {
        var flakes = new Flakes();
        hosted(flakes, 0);
        ItemStack stack = new ItemStack(flakes, 3, 0);
        world.setBlock(0, 64, 0, Blocks.snow_layer, 2, 2);
        assertTrue(flakes.onItemUse(stack, player, world, 0, 64, 0, 1, 0, 0, 0));
        assertEquals(3, world.getBlockMetadata(0, 64, 0));
        assertEquals(2, stack.mcc$count());
    }

    private static List<Object> boxes(Block block, GridWorld1710 world) {
        List<Object> boxes = new ArrayList<>();
        block.addCollisionBoxesToList(world, 0, 64, 0, AxisAlignedBB.getBoundingBox(-1, 63, -1, 2, 66, 2), boxes, (Entity) null);
        return boxes;
    }

    @Test
    void pistonHead() {
        var head = new PistonHead();
        world.setBlock(0, 64, 0, head, 1, 2);
        var boxes = boxes(head, world);
        assertEquals(2, boxes.size());
        assertEquals(64.75, ((AxisAlignedBB) boxes.get(0)).minY);
        assertEquals(64.75, ((AxisAlignedBB) boxes.get(1)).maxY);
        assertEquals(0.375, ((AxisAlignedBB) boxes.get(1)).minX);
        head.setBlockBoundsBasedOnState(world, 0, 64, 0);
        assertEquals(0.75, head.getBlockBoundsMinY());
        assertEquals(17, head.getRenderType());
        assertFalse(head.isOpaqueCube());
        assertFalse(head.canPlaceBlockAt(world, 5, 64, 5));
        assertEquals(5, BlockPistonExtension.getDirectionMeta(7));
        head.onNeighborBlockChange(world, 0, 64, 0, Blocks.stone);
        assertSame(Blocks.air, world.getBlock(0, 64, 0), "no piston behind it");
        world.setBlock(0, 63, 0, Blocks.piston, 1, 2);
        head.breakBlock(world, 0, 64, 0, head, 1);
        assertSame(Blocks.piston, world.getBlock(0, 63, 0), "a piston that is not extended stays");
        PlayerCapabilities.mcc$set$isCreativeMode(player.capabilities, true);
        head.onBlockHarvested(world, 0, 64, 0, 1, player);
        assertSame(Blocks.air, world.getBlock(0, 63, 0));
    }
}
