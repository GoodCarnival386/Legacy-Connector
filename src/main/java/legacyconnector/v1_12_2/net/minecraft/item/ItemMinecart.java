package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.block.BlockDispenser;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRailBase;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import legacyconnector.v1_12_2.net.minecraft.dispenser.IBehaviorDispenseItem;
import legacyconnector.v1_12_2.net.minecraft.dispenser.IBlockSource;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecart;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 minecart item of a cart kind: used on a rail, places that cart (the modern minecart item of the kind). */
public class ItemMinecart extends Item {
    private final EntityMinecart.Type minecartType;

    public ItemMinecart(EntityMinecart.Type typeIn) {
        this.maxStackSize = 1;
        this.minecartType = typeIn;
        setCreativeTab(legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs.TRANSPORTATION);
        legacyconnector.v1_12_2.net.minecraft.block.BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(this, MINECART_DISPENSER_BEHAVIOR);
    }

    /** Dispensers put the cart on the rail in front of them, or on the one below that place; without a rail they drop the item. */
    private static final IBehaviorDispenseItem MINECART_DISPENSER_BEHAVIOR = new BehaviorDefaultDispenseItem() {
        private final BehaviorDefaultDispenseItem behaviourDefaultDispenseItem = new BehaviorDefaultDispenseItem();

        @Override
        public ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
            EnumFacing facing = source.getBlockState().getValue(BlockDispenser.FACING);
            World world = source.getWorld();
            BlockPos front = source.getBlockPos().offset(facing);
            IBlockState there = world.getBlockState(front);
            double up;
            if (BlockRailBase.isRailBlock(there)) {
                up = ascending(world, front, there) ? 0.6D : 0.1D;
            } else {
                IBlockState below = world.getBlockState(front.down());
                if (there.getMaterial() != Material.AIR || !BlockRailBase.isRailBlock(below)) return behaviourDefaultDispenseItem.dispense(source, stack);
                up = facing != EnumFacing.DOWN && ascending(world, front.down(), below) ? -0.4D : -0.9D;
            }
            EntityMinecart cart = EntityMinecart.create(world, source.getX() + facing.getXOffset() * 1.125D, Math.floor(source.getY()) + facing.getYOffset() + up,
                    source.getZ() + facing.getZOffset() * 1.125D, ((ItemMinecart) stack.getItem()).minecartType);
            if (stack.hasDisplayName()) cart.setCustomNameTag(stack.getDisplayName());
            world.spawnEntity(cart);
            stack.shrink(1);
            return stack;
        }

        private boolean ascending(World world, BlockPos pos, IBlockState state) {
            return state.getBlock() instanceof BlockRailBase rail && rail.getRailDirection(world, pos, state, null).isAscending();
        }

        @Override
        protected void playDispenseSound(IBlockSource source) {
            source.getWorld().playEvent(1000, source.getBlockPos(), 0);
        }
    };

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult onItemUse(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
            legacyconnector.v1_12_2.net.minecraft.world.World worldIn, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos,
            legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing, float hitX, float hitY,
            float hitZ) {
        return mcc$useOnModern(mcc$modernItem(), player, worldIn, pos, hand, facing, hitX, hitY, hitZ);
    }

    private net.minecraft.world.item.Item mcc$modernItem() {
        if (minecartType == null) return net.minecraft.world.item.Items.MINECART;
        return switch (minecartType) {
            case CHEST -> net.minecraft.world.item.Items.CHEST_MINECART;
            case FURNACE -> net.minecraft.world.item.Items.FURNACE_MINECART;
            case TNT -> net.minecraft.world.item.Items.TNT_MINECART;
            case HOPPER -> net.minecraft.world.item.Items.HOPPER_MINECART;
            case COMMAND_BLOCK -> net.minecraft.world.item.Items.COMMAND_BLOCK_MINECART;
            default -> net.minecraft.world.item.Items.MINECART;
        };
    }
}
