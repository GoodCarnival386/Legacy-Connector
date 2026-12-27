package testmod1710;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockCake;
import legacyconnector.v1_7_10.net.minecraft.block.BlockChest;
import legacyconnector.v1_7_10.net.minecraft.block.BlockCrops;
import legacyconnector.v1_7_10.net.minecraft.block.BlockDoor;
import legacyconnector.v1_7_10.net.minecraft.block.BlockDoublePlant;
import legacyconnector.v1_7_10.net.minecraft.block.BlockLeaves;
import legacyconnector.v1_7_10.net.minecraft.block.BlockMobSpawner;
import legacyconnector.v1_7_10.net.minecraft.block.BlockOldLeaf;
import legacyconnector.v1_7_10.net.minecraft.block.BlockOre;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemPotion;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's leaves, crops, ores, chests, cakes, doors, tall plants and potions that leave to the game's classes what those did. */
public final class OwnKinds1710 {
    private OwnKinds1710() {}

    /** What the blocks dropped into the world: the item, the count and the damage. */
    public static final List<ItemStack> DROPS = new ArrayList<>();

    /** Dice that always show the same (or the highest side there is). */
    public static final class Dice extends Random {
        private final int shown;

        public Dice(int shown) {
            this.shown = shown;
        }

        @Override
        public int nextInt(int sides) {
            return Math.min(shown, sides - 1);
        }
    }

    public static class Leaves extends BlockLeaves {
        public int extra = -1;

        @Override public IIcon getIcon(int side, int meta) { return null; }
        @Override public String[] func_150125_e() { return new String[] {"own"}; }
        @Override public Item getItemDropped(int meta, Random random, int fortune) { return Items.stick; }
        @Override public void func_150124_c(World world, int x, int y, int z, int meta, int chance) { extra = chance; }
    }

    public static class JungleLeaves extends BlockOldLeaf {
        public JungleLeaves() { super(); }
        @Override public Item getItemDropped(int meta, Random random, int fortune) { return Items.stick; }
    }

    public static class Crop extends BlockCrops {
        public Crop() { super(); }
        @Override public Item getSeed() { return Items.stick; }
        @Override public Item getCrop() { return Items.coal; }
        @Override public void dropBlockAsItem(World world, int x, int y, int z, ItemStack stack) { DROPS.add(stack); }
    }

    public static class Ore extends BlockOre {
        public Ore() { super(); }
        @Override public Item getItemDropped(int meta, Random random, int fortune) { return Items.coal; }
        @Override public int quantityDropped(Random random) { return 2; }
    }

    public static class Spawner extends BlockMobSpawner {
        public Spawner() { super(); }
    }

    public static class Chest extends BlockChest {
        public Chest(int type) { super(type); }
    }

    public static class Cake extends BlockCake {
        public Cake() { super(); }
    }

    public static class Door extends BlockDoor {
        public Door(Material material) { super(material); }
    }

    public static class TallPlant extends BlockDoublePlant {
        @Override public void dropBlockAsItem(World world, int x, int y, int z, ItemStack stack) { DROPS.add(stack); }
        @Override public Item getItemDropped(int meta, Random random, int fortune) {
            return super.getItemDropped(meta, random, fortune) == null && ((meta & 8) != 0 || (meta & 7) == 2 || (meta & 7) == 3) ? null : Items.stick;
        }
    }

    /** One potion of speed, whatever the damage. */
    public static class Potion extends ItemPotion {
        public final List<PotionEffect> effects = List.of(new PotionEffect(1, 200, 1));

        public Potion() { super(); }
        @Override public List<PotionEffect> getEffects(ItemStack stack) { return effects; }
    }

    /** A room for chests: remembers the piles that fly out. */
    public static final class Room extends World {
        public final Map<List<Integer>, Block> blocks = new HashMap<>();
        public final Map<List<Integer>, TileEntity> tiles = new HashMap<>();
        public final List<ItemStack> piles = new ArrayList<>();
        public int told;

        public Room(net.minecraft.world.level.LevelAccessor level) { super(level); }

        @Override public Block getBlock(int x, int y, int z) { return blocks.getOrDefault(List.of(x, y, z), Blocks.air); }
        @Override public TileEntity getTileEntity(int x, int y, int z) { return tiles.get(List.of(x, y, z)); }
        @Override public void removeTileEntity(int x, int y, int z) { tiles.remove(List.of(x, y, z)); }
        @Override public List getEntitiesWithinAABB(Class type, AxisAlignedBB box) { return List.of(); }
        @Override public boolean isSideSolid(int x, int y, int z, legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection side) { return false; }
        @Override public void func_147453_f(int x, int y, int z, Block block) { told++; }
        @Override public boolean spawnEntityInWorld(Entity entity) { return piles.add(((EntityItem) entity).getEntityItem()); }
    }

    /** A hungry player who remembers what it was given to use. */
    public static final class Guest extends Eater1710 {
        public ItemStack used;
        public int useTicks;
        private legacyconnector.v1_7_10.net.minecraft.util.FoodStats food;

        private Guest() { super(null); }

        public static Guest make() throws ReflectiveOperationException {
            var guest = org.kylebeep.legacyconnector.Allocated.of(Guest.class);
            guest.effects = new ArrayList<>();
            guest.food = new legacyconnector.v1_7_10.net.minecraft.util.FoodStats();
            org.kylebeep.legacyconnector.Allocated.set(guest, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer.class, "capabilities",
                    new legacyconnector.v1_7_10.net.minecraft.entity.player.PlayerCapabilities());
            return guest;
        }

        @Override public boolean canEat(boolean always) { return true; }
        @Override public legacyconnector.v1_7_10.net.minecraft.util.FoodStats getFoodStats() { return food; }

        @Override
        public void setItemInUse(ItemStack stack, int ticks) {
            used = stack;
            useTicks = ticks;
        }
    }

    public static class Fire extends legacyconnector.v1_7_10.net.minecraft.block.BlockFire {
        public Fire() { super(); }
    }

    /** Burns as well as wool does. */
    public static class Tinder extends Block {
        public Tinder() { super(Material.cloth); }
        @Override public int getFlammability(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z,
                legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection face) { return 60; }
        @Override public int getFireSpreadSpeed(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z,
                legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection face) { return 30; }
        @Override public boolean isFlammable(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z,
                legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection face) { return true; }
    }

    public static class Pot extends legacyconnector.v1_7_10.net.minecraft.block.BlockFlowerPot { }

    public static class Grass extends legacyconnector.v1_7_10.net.minecraft.block.BlockTallGrass {
        public Grass() { super(); }
    }

    public static class Slab extends legacyconnector.v1_7_10.net.minecraft.block.BlockWoodSlab {
        public Slab() { super(false); }
    }

    /** Stone all around but where something is put; fires in it are asked by hand. */
    public static final class Hearth extends BlockWorld1710 {
        public final Map<List<Integer>, Integer> metas = new HashMap<>();
        public final List<Integer> delays = new ArrayList<>();
        public boolean rain;

        @Override public int getBlockMetadata(int x, int y, int z) { return metas.getOrDefault(List.of(x, y, z), 0); }
        @Override public boolean setBlock(int x, int y, int z, Block block, int meta, int flags) {
            metas.put(List.of(x, y, z), meta);
            return super.setBlock(x, y, z, block, meta, flags);
        }
        @Override public boolean setBlockMetadataWithNotify(int x, int y, int z, int meta, int flags) {
            metas.put(List.of(x, y, z), meta);
            return true;
        }
        @Override public boolean isSideSolid(int x, int y, int z, legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection side, boolean other) {
            return getBlock(x, y, z) == Blocks.stone;
        }
        @Override public boolean isRaining() { return rain; }
        @Override public boolean canLightningStrikeAt(int x, int y, int z) { return rain; }
        @Override public boolean isBlockHighHumidity(int x, int y, int z) { return false; }
        @Override public void scheduleBlockUpdate(int x, int y, int z, Block block, int delay) { delays.add(delay); }
        @Override public legacyconnector.v1_7_10.net.minecraft.world.GameRules getGameRules() {
            var rules = new legacyconnector.v1_7_10.net.minecraft.world.GameRules();
            rules.setOrCreateGameRule("doFireTick", "true");
            return rules;
        }
    }

    /** A block that notes which picture it was asked for. */
    public static class Pictured extends Block {
        public String asked;

        public Pictured() { super(Material.rock); }

        @Override public IIcon getIcon(int side, int meta) {
            asked = side + ":" + meta;
            return null;
        }
    }

    /** Crops that remember the Fortune their drops are asked with. */
    public static class AskedCrop extends BlockCrops {
        private final List<Integer> asked;

        public AskedCrop(List<Integer> asked) {
            super();
            this.asked = asked;
        }

        @Override
        public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
            asked.add(fortune);
            return new ArrayList<>();
        }
    }

    /** The same with a plain block, which gives one apple. */
    public static class AskedStone extends Block {
        private final List<Integer> asked;

        public AskedStone(List<Integer> asked) {
            super(Material.rock);
            this.asked = asked;
        }

        @Override
        public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
            asked.add(fortune);
            return new ArrayList<>(List.of(new ItemStack(Items.apple)));
        }
    }

    /** Drops a stick beside what the game's own way gives. */
    public static class SecondDrop extends Block {
        public final List<String> asked = new ArrayList<>();

        public SecondDrop() { super(Material.rock); }

        @Override
        public void dropBlockAsItemWithChance(World world, int x, int y, int z, int meta, float chance, int fortune) {
            asked.add(meta + " " + chance + " " + fortune);
            super.dropBlockAsItemWithChance(world, x, y, z, meta, chance, fortune);
            dropBlockAsItem(world, x, y, z, new ItemStack(Items.stick));
        }

        @Override
        public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
            return new ArrayList<>(List.of(new ItemStack(Items.apple)));
        }
    }
}
