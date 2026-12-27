package legacyconnector.v1_12_2.net.minecraft.block;

import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyDirection;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.EnumDyeColor;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityShulkerBox;
import legacyconnector.v1_12_2.net.minecraft.util.EnumBlockRenderType;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 shulker boxes: one block per colour, opening towards a facing (the metadata); broken, they drop themselves with their contents
 * in the item's BlockEntityTag.
 */
public class BlockShulkerBox extends BlockContainer {
    public static final legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyEnum<EnumFacing> FACING = PropertyDirection.create("facing");
    private final EnumDyeColor color;

    public BlockShulkerBox(EnumDyeColor colorIn) {
        super(Material.ROCK, MapColor.AIR);
        this.color = colorIn;
        setCreativeTab(CreativeTabs.DECORATIONS);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.UP));
    }

    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta) {
        return new TileEntityShulkerBox();
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, EntityPlayer playerIn, EnumHand hand, EnumFacing facing, float hitX,
            float hitY, float hitZ) {
        if (mcc$vanilla != null) return super.onBlockActivated(worldIn, pos, state, playerIn, hand, facing, hitX, hitY, hitZ);
        if (worldIn.isRemote || playerIn.isSpectator()) return true;
        if (!(worldIn.getTileEntity(pos) instanceof TileEntityShulkerBox box)) return false;
        EnumFacing f = state.getValue(FACING);
        boolean opens = true;
        if (box.getAnimationStatus() == TileEntityShulkerBox.AnimationStatus.CLOSED) { // room for the lid: half a block
            var lid = FULL_BLOCK_AABB.expand(0.5F * f.getXOffset(), 0.5F * f.getYOffset(), 0.5F * f.getZOffset())
                    .contract(f.getXOffset(), f.getYOffset(), f.getZOffset());
            opens = !worldIn.collidesWithAnyBlock(lid.offset(pos.offset(f)));
        }
        if (opens) {
            playerIn.addStat(legacyconnector.v1_12_2.net.minecraft.stats.StatList.OPEN_SHULKER_BOX);
            playerIn.displayGUIChest(box);
        }
        return true;
    }

    @Override
    public IBlockState getStateForPlacement(World worldIn, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
            EntityLivingBase placer) {
        return getDefaultState().withProperty(FACING, facing);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta));
    }

    /** Drops itself with its contents (unless creative-broken empty). */
    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state) {
        TileEntity te = worldIn.getTileEntity(pos);
        if (te instanceof TileEntityShulkerBox box && !box.isCleared() && box.shouldDrop()) {
            ItemStack stack = new ItemStack(Item.getItemFromBlock(this));
            NBTTagCompound tag = new NBTTagCompound();
            NBTTagCompound entityTag = new NBTTagCompound();
            tag.setTag("BlockEntityTag", box.saveToNbt(entityTag));
            stack.setTagCompound(tag);
            if (box.hasCustomName()) {
                stack.setStackDisplayName(box.getName());
                box.setCustomName("");
            }
            spawnAsEntity(worldIn, pos, stack);
        }
        if (te instanceof TileEntityShulkerBox) worldIn.updateComparatorOutputLevel(pos, state.getBlock());
        super.breakBlock(worldIn, pos, state);
    }

    @Override
    public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        if (org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.superToVanilla(this, "onBlockPlacedBy")) return; // a mod's block running in a vanilla one: the game placed it its way
        if (stack.hasDisplayName()) {
            TileEntity te = worldIn.getTileEntity(pos);
            if (te instanceof TileEntityShulkerBox box) box.setCustomName(stack.getDisplayName());
        }
    }

    @Override
    public MapColor getMapColor(IBlockState state, IBlockAccess worldIn, BlockPos pos) {
        return blockMapColor; // the same for every colour
    }

    @Override
    public ItemStack getItem(World worldIn, BlockPos pos, IBlockState state) {
        ItemStack stack = super.getItem(worldIn, pos, state);
        TileEntity te = worldIn.getTileEntity(pos);
        if (te instanceof TileEntityShulkerBox box) {
            NBTTagCompound data = box.saveToNbt(new NBTTagCompound());
            if (!data.isEmpty()) stack.setTagInfo("BlockEntityTag", data);
        }
        return stack;
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState blockState, World worldIn, BlockPos pos) {
        return legacyconnector.v1_12_2.net.minecraft.inventory.Container.calcRedstoneFromInventory((legacyconnector.v1_12_2.net.minecraft.inventory.IInventory) worldIn.getTileEntity(pos));
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rot) {
        return state.withProperty(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirrorIn) {
        return state.withRotation(mirrorIn.toRotation(state.getValue(FACING)));
    }

    /** The colour of the box (null for the undyed purple box of 1.12, which is purple). */
    public EnumDyeColor getColor() {
        return color;
    }

    public static Block getBlockByColor(EnumDyeColor colorIn) {
        String name = colorIn == null ? "purple_shulker_box" : (colorIn == EnumDyeColor.SILVER ? "silver" : colorIn.getName()) + "_shulker_box";
        return getBlockFromName("minecraft:" + name);
    }

    public static ItemStack getColoredItemStack(EnumDyeColor colorIn) {
        return new ItemStack(getBlockByColor(colorIn));
    }

    public static EnumDyeColor getColorFromItem(Item itemIn) {
        return getColorFromBlock(Block.getBlockFromItem(itemIn));
    }

    public static EnumDyeColor getColorFromBlock(Block blockIn) {
        return blockIn instanceof BlockShulkerBox box ? box.getColor() : EnumDyeColor.PURPLE;
    }

    @Override
    public boolean causesSuffocation(IBlockState state) {
        return true;
    }

    /** Nothing: {@link #breakBlock} drops the box with what is in it. */
    @Override
    public void dropBlockAsItemWithChance(World worldIn, BlockPos pos, IBlockState state, float chance, int fortune) {}

    @Override
    public void onBlockHarvested(World worldIn, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (worldIn.getTileEntity(pos) instanceof TileEntityShulkerBox box) {
            box.setDestroyedByCreativePlayer(legacyconnector.v1_12_2.net.minecraft.entity.player.PlayerCapabilities.mcc$get$isCreativeMode(EntityPlayer.mcc$get$capabilities(player)));
            box.fillWithLoot(player);
        }
    }

    /** As high as its lid is lifted. */
    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return source.getTileEntity(pos) instanceof TileEntityShulkerBox box ? box.getBoundingBox(state) : FULL_BLOCK_AABB;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.block.material.EnumPushReaction getPushReaction(IBlockState state) {
        return legacyconnector.v1_12_2.net.minecraft.block.material.EnumPushReaction.DESTROY;
    }

    /** Solid while shut; open, only its two ends are. */
    @Override
    public legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        if (mcc$vanilla != null) return super.getBlockFaceShape(worldIn, state, pos, face);
        if (worldIn.getTileEntity(pos) instanceof TileEntityShulkerBox box) {
            var lid = box.getAnimationStatus();
            EnumFacing f = state.getValue(FACING);
            if (lid != TileEntityShulkerBox.AnimationStatus.CLOSED
                    && !(lid == TileEntityShulkerBox.AnimationStatus.OPENED && (f == face || f.getOpposite() == face))) {
                return legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape.UNDEFINED;
            }
        }
        return legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape.SOLID;
    }

    /** The first five stacks in it, and how many more there are. */
    @Override
    public void addInformation(ItemStack stack, World player, java.util.List<String> tooltip, legacyconnector.v1_12_2.net.minecraft.client.util.ITooltipFlag advanced) {
        super.addInformation(stack, player, tooltip, advanced);
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey("BlockEntityTag", 10)) return;
        NBTTagCompound inside = tag.getCompoundTag("BlockEntityTag");
        if (inside.hasKey("LootTable", 8)) tooltip.add("???????");
        if (!inside.hasKey("Items", 9)) return;
        var items = legacyconnector.v1_12_2.net.minecraft.util.NonNullList.withSize(27, ItemStack.EMPTY);
        legacyconnector.v1_12_2.net.minecraft.inventory.ItemStackHelper.loadAllItems(inside, items);
        int shown = 0, all = 0;
        for (ItemStack item : items) {
            if (item.isEmpty()) continue;
            all++;
            if (shown > 4) continue;
            shown++;
            tooltip.add(String.format("%s x%d", item.getDisplayName(), item.getCount()));
        }
        if (all > shown) {
            tooltip.add(String.format(legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting.ITALIC
                    + legacyconnector.v1_12_2.net.minecraft.util.text.translation.I18n.translateToLocal("container.shulkerBox.more"), all - shown));
        }
    }
}
