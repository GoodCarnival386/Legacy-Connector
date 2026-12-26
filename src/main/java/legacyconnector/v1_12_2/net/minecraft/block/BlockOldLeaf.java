package legacyconnector.v1_12_2.net.minecraft.block;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyEnum;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2's first leaves block: oak, spruce, birch and jungle (bits 0-1), not decayable (bit 2), checking decay (bit 3). */
public class BlockOldLeaf extends BlockLeaves {
    public static final PropertyEnum<BlockPlanks.EnumType> VARIANT = PropertyEnum.create("variant", BlockPlanks.EnumType.class,
            t -> t.getMetadata() < 4);

    public BlockOldLeaf() {
        setDefaultState(blockState.getBaseState().withProperty(VARIANT, BlockPlanks.EnumType.OAK).withProperty(CHECK_DECAY, true)
                .withProperty(DECAYABLE, true));
    }

    /** Oak leaves drop an apple one time in {@code chance}. */
    @Override
    protected void dropApple(World worldIn, BlockPos pos, IBlockState state, int chance) {
        if (state.getValue(VARIANT) == BlockPlanks.EnumType.OAK && worldIn.rand.nextInt(chance) == 0) {
            spawnAsEntity(worldIn, pos, new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.APPLE));
        }
    }

    @Override
    protected int getSaplingDropChance(IBlockState state) {
        return state.getValue(VARIANT) == BlockPlanks.EnumType.JUNGLE ? 40 : super.getSaplingDropChance(state);
    }

    @Override
    public void getSubBlocks(CreativeTabs itemIn, NonNullList<ItemStack> items) {
        for (int i = 0; i < 4; i++) items.add(new ItemStack(this, 1, i));
    }

    @Override
    protected ItemStack getSilkTouchDrop(IBlockState state) {
        return new ItemStack(legacyconnector.v1_12_2.net.minecraft.item.Item.getItemFromBlock(this), 1, state.getValue(VARIANT).getMetadata());
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(VARIANT, getWoodType(meta)).withProperty(DECAYABLE, (meta & 4) == 0).withProperty(CHECK_DECAY, (meta & 8) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int i = state.getValue(VARIANT).getMetadata();
        if (!state.getValue(DECAYABLE)) i |= 4;
        if (state.getValue(CHECK_DECAY)) i |= 8;
        return i;
    }

    /** The wood of the leaves of a metadata. */
    public BlockPlanks.EnumType getWoodType(int meta) {
        return BlockPlanks.EnumType.byMetadata((meta & 3) % 4);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, VARIANT, CHECK_DECAY, DECAYABLE);
    }

    @Override
    public int damageDropped(IBlockState state) {
        return state.getValue(VARIANT).getMetadata();
    }

    public List<ItemStack> onSheared(ItemStack item, IBlockAccess world, BlockPos pos, int fortune) {
        return java.util.List.of(new ItemStack(this, 1, world.getBlockState(pos).getValue(VARIANT).getMetadata()));
    }

    // 1.8, client only: the class tinted itself, so a mod's subclass needs no colour of its own (from 1.9 on only the game's own blocks had a handler)

    /** Spruce and birch have a colour of their own, 0 for the others. */
    private int mcc$ownColour(IBlockState state) {
        if (state == null || state.getBlock() != this) return 0;
        BlockPlanks.EnumType type = state.getValue(VARIANT);
        return type == BlockPlanks.EnumType.SPRUCE ? legacyconnector.v1_12_2.net.minecraft.world.ColorizerFoliage.getFoliageColorPine() : type == BlockPlanks.EnumType.BIRCH ? legacyconnector.v1_12_2.net.minecraft.world.ColorizerFoliage.getFoliageColorBirch() : 0;
    }

    @Override
    public int getRenderColor(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state) {
        int own = mcc$ownColour(state);
        return own != 0 ? own : super.getRenderColor(state);
    }

    @Override
    public int colorMultiplier(legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, int renderPass) {
        int own = mcc$ownColour(world.getBlockState(pos));
        return own != 0 ? own : super.colorMultiplier(world, pos, renderPass);
    }

    /** Shears took what onSheared gives before the block broke: nothing falls here. */
    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos,
            IBlockState state, TileEntity te, ItemStack stack) {
        if (mcc$vanilla == null && !world.isRemote && stack.getItem() == legacyconnector.v1_12_2.net.minecraft.init.Items.SHEARS) {
            player.addStat(legacyconnector.v1_12_2.net.minecraft.stats.StatList.getBlockStats(this));
        } else {
            super.harvestBlock(world, player, pos, state, te, stack);
        }
    }
}
