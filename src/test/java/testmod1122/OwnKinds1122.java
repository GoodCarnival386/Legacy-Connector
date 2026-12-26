package testmod1122;

import java.util.Map;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockCake;
import legacyconnector.v1_12_2.net.minecraft.block.BlockCocoa;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDoublePlant;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFire;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFlower;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFlowerPot;
import legacyconnector.v1_12_2.net.minecraft.block.BlockLadder;
import legacyconnector.v1_12_2.net.minecraft.block.BlockPortal;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSlab;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTorch;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.IProperty;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.GameRules;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Blocks of a mod that only extend one of the game's kinds, and a dry world of a table of states that notes what is set. */
public final class OwnKinds1122 {
    private OwnKinds1122() {}

    public static class Place extends PlainKinds1122.Notes {
        public TileEntity tile;
        public boolean fireTicks;

        protected Place() {}

        @Override public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
            put(pos, state);
            log.add("set " + pos.getY() + " " + (state.getMaterial() == Material.AIR ? "air" : state.getBlock().getClass().getSimpleName()) + " " + flags);
            return true;
        }
        @Override public TileEntity getTileEntity(BlockPos pos) { return tile; }
        @Override public boolean isAirBlock(BlockPos pos) { return getBlockState(pos).getMaterial() == Material.AIR; }
        @Override public boolean isAreaLoaded(BlockPos center, int radius) { return true; }
        @Override public boolean isRaining() { return false; }
        @Override public boolean isRainingAt(BlockPos pos) { return false; }
        @Override public boolean isBlockinHighHumidity(BlockPos pos) { return false; }
        @Override public void scheduleUpdate(BlockPos pos, Block block, int delay) { log.add("later " + (delay >= 30 && delay < 40)); }
        @Override public GameRules getGameRules() {
            GameRules rules = new GameRules();
            rules.setOrCreateGameRule("doFireTick", String.valueOf(fireTicks));
            return rules;
        }
    }

    /** Burns well: a flammability above every chance fire takes. */
    public static class Tinder extends Block {
        public Tinder() { super(Material.WOOD); }
        @Override public int getFlammability(IBlockAccess world, BlockPos pos, EnumFacing face) { return 1000; }
        @Override public int getFireSpreadSpeed(IBlockAccess world, BlockPos pos, EnumFacing face) { return 60; }
    }

    public static class Fire extends BlockFire { public Fire() {} }
    public static class Torch extends BlockTorch { public Torch() {} }
    public static class Rungs extends BlockLadder { public Rungs() {} }
    public static class Cake extends BlockCake { public Cake() {} }
    public static class Pod extends BlockCocoa { public Pod() {} }
    public static class Portal extends BlockPortal { public Portal() {} }
    public static class Pot extends BlockFlowerPot { public Pot() {} }

    public static class Flower extends BlockFlower {
        public Flower() {}
        @Override public EnumFlowerColor getBlockType() { return EnumFlowerColor.RED; }
    }

    public static class Tall extends BlockDoublePlant {
        public int drops;
        public Tall() {}
        @Override public void dropBlockAsItemWithChance(World world, BlockPos pos, IBlockState state, float chance, int fortune) { ++drops; }
    }

    public static class Slab extends BlockSlab {
        private static final PropertyBool KIND = PropertyBool.create("kind");
        private final boolean twice;
        public Slab(boolean twice) { super(Material.ROCK); this.twice = twice; }
        @Override public String getTranslationKey(int meta) { return "slab"; }
        @Override public boolean isDouble() { return twice; }
        @Override public IProperty<?> getVariantProperty() { return KIND; }
        @Override public Comparable<?> getTypeForItem(ItemStack stack) { return false; }
        @Override public BlockStateContainer createBlockState() { return new BlockStateContainer(this, HALF, KIND); }
        @Override public int getMetaFromState(IBlockState state) { return state.getValue(HALF) == EnumBlockHalf.TOP ? 8 : 0; }
    }

    public static class Rail extends legacyconnector.v1_12_2.net.minecraft.block.BlockRail {
        public Rail() { super(); }
    }

    public static class Fence extends legacyconnector.v1_12_2.net.minecraft.block.BlockFence {
        public Fence() { super(legacyconnector.v1_12_2.net.minecraft.block.material.Material.WOOD); }
    }

    /** Wings a mod wears on the chest. */
    public static class Wings extends legacyconnector.v1_12_2.net.minecraft.item.ItemElytra {
        @Override public EntityEquipmentSlot getEquipmentSlot(ItemStack stack) { return EntityEquipmentSlot.CHEST; }
    }

    /** A player who is nothing but what they hold and wear. */
    public static class Dresser extends EntityPlayer {
        public Map<EntityEquipmentSlot, ItemStack> slots;

        protected Dresser() { super(null, null); }

        @Override public ItemStack getHeldItem(EnumHand hand) { return getItemStackFromSlot(EntityEquipmentSlot.MAINHAND); }
        @Override public ItemStack getItemStackFromSlot(EntityEquipmentSlot slot) { return slots.getOrDefault(slot, ItemStack.EMPTY); }
        @Override public void setItemStackToSlot(EntityEquipmentSlot slot, ItemStack stack) { slots.put(slot, stack); }
        @Override public boolean isSpectator() { return false; }
        @Override public boolean isCreative() { return false; }
    }

    public static Random always(int answer) {
        return new Random() {
            @Override public int nextInt(int bound) { return Math.min(answer, bound - 1); }
        };
    }
}
