package legacyconnector.v1_7_10.net.minecraft.block;

/**
 * Generated shell of the 1.7.10 class {@code net.minecraft.block.BlockTallGrass}: correct type hierarchy for {@code instanceof} checks and
 * subclassing, legacy constructors, inherited default behaviour. Vanilla-specific logic is not ported yet.
 * Regenerate with tools/gen_vanilla_shims.py; replace with a hand-written class to add behaviour.
 */
public class BlockTallGrass extends legacyconnector.v1_7_10.net.minecraft.block.BlockBush implements legacyconnector.v1_7_10.net.minecraft.block.IGrowable, legacyconnector.v1_7_10.net.minecraftforge.common.IShearable {
    public BlockTallGrass(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockTallGrass(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        super(material);
    }

    protected BlockTallGrass() {
        this(legacyconnector.v1_7_10.net.minecraft.block.material.Material.vine);
        setBlockBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.8F, 0.9F);
    }

    @Override
    public boolean canFertilize(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, boolean isClient) {
        return world.getBlockMetadata(x, y, z) != 0;
    }

    @Override
    public boolean shouldFertilize(legacyconnector.v1_7_10.net.minecraft.world.World world, java.util.Random random, int x, int y, int z) {
        return true;
    }

    @Override
    public void fertilize(legacyconnector.v1_7_10.net.minecraft.world.World world, java.util.Random random, int x, int y, int z) {
        int type = world.getBlockMetadata(x, y, z) == 2 ? 3 : 2;
        if (legacyconnector.v1_7_10.net.minecraft.init.Blocks.double_plant.canPlaceBlockAt(world, x, y, z)) legacyconnector.v1_7_10.net.minecraft.init.Blocks.double_plant.func_149889_c(world, x, y, z, type, 2);
    }

    @Override
    public int getRenderColor(int meta) {
        return meta == 0 ? 0xFFFFFF : legacyconnector.v1_7_10.net.minecraft.world.ColorizerGrass.getGrassColor(0.5D, 1.0D);
    }

    @Override
    public int colorMultiplier(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        if (mcc$vanilla == null && world.getBlockMetadata(x, y, z) == 0) return 0xFFFFFF;
        return world.mcc$blockTint(x, y, z, 0);
    }

    private static final String[] mcc$iconNames = {"deadbush", "tallgrass", "fern"};
    private legacyconnector.v1_7_10.net.minecraft.util.IIcon[] icons;

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIcon(int side, int meta) {
        if (mcc$vanilla != null || blockIndexInTexture >= 0 || icons == null) return super.getIcon(side, meta);
        return icons[meta >= icons.length ? 0 : meta];
    }

    @Override
    public void registerBlockIcons(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister register) {
        icons = new legacyconnector.v1_7_10.net.minecraft.util.IIcon[mcc$iconNames.length];
        for (int i = 0; i < icons.length; i++) icons[i] = register.registerIcon(mcc$iconNames[i]);
    }

    /** Forge: shears take the plant itself. */
    @Override
    public boolean isShearable(legacyconnector.v1_7_10.net.minecraft.item.ItemStack item, legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public java.util.ArrayList<legacyconnector.v1_7_10.net.minecraft.item.ItemStack> onSheared(legacyconnector.v1_7_10.net.minecraft.item.ItemStack item, legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int fortune) {
        java.util.ArrayList<legacyconnector.v1_7_10.net.minecraft.item.ItemStack> ret = new java.util.ArrayList<>();
        ret.add(new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(this, 1, world.getBlockMetadata(x, y, z)));
        return ret;
    }

    // ------------------------------------------------------------------ what a mod's grass inherits; the game's is asked in its modern block

    /** One in eight drops a seed, never itself. */
    @Override
    public java.util.ArrayList<legacyconnector.v1_7_10.net.minecraft.item.ItemStack> getDrops(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int metadata, int fortune) {
        if (mcc$vanilla != null || world == null) return super.getDrops(world, x, y, z, metadata, fortune);
        java.util.ArrayList<legacyconnector.v1_7_10.net.minecraft.item.ItemStack> drops = new java.util.ArrayList<>();
        if (world.rand.nextInt(8) != 0) return drops;
        var seed = legacyconnector.v1_7_10.net.minecraftforge.common.ForgeHooks.getGrassSeed(world);
        if (seed != null) drops.add(seed);
        return drops;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItemDropped(int meta, java.util.Random random, int fortune) {
        return mcc$vanilla != null ? super.getItemDropped(meta, random, fortune) : null;
    }

    @Override
    public int quantityDroppedWithBonus(int fortune, java.util.Random random) {
        return mcc$vanilla != null ? super.quantityDroppedWithBonus(fortune, random) : 1 + random.nextInt(fortune * 2 + 1);
    }

    @Override
    public int getDamageValue(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        return mcc$vanilla != null ? super.getDamageValue(world, x, y, z) : world.getBlockMetadata(x, y, z);
    }

    @Override
    public void getSubBlocks(legacyconnector.v1_7_10.net.minecraft.item.Item item, legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs tab, java.util.List list) {
        if (mcc$vanilla != null) super.getSubBlocks(item, tab, list);
        else for (int meta = 1; meta < 3; ++meta) list.add(new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(item, 1, meta));
    }

    @Override
    public int getBlockColor() {
        return legacyconnector.v1_7_10.net.minecraft.world.ColorizerGrass.getGrassColor(0.5D, 1.0D);
    }
}
