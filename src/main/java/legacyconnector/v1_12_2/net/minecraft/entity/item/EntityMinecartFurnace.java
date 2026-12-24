package legacyconnector.v1_12_2.net.minecraft.entity.item;

import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 furnace minecart (pushes itself while it has fuel). */
public class EntityMinecartFurnace extends EntityMinecart {
    public EntityMinecartFurnace(World world) {
        super(world);
    }

    public EntityMinecartFurnace(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    protected EntityMinecartFurnace(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    private static final legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter<Boolean> POWERED = legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager
            .createKey(EntityMinecartFurnace.class, legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers.BOOLEAN);

    @Override
    protected void entityInit() {
        super.entityInit();
        getDataManager().register(POWERED, false);
    }

    /** Whether the furnace burns (it shows lit then). */
    protected boolean isMinecartPowered() {
        return getDataManager().get(POWERED);
    }

    protected void setMinecartPowered(boolean powered) {
        getDataManager().set(POWERED, powered);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState getDefaultDisplayTile() {
        return (isMinecartPowered() ? legacyconnector.v1_12_2.net.minecraft.init.Blocks.LIT_FURNACE : legacyconnector.v1_12_2.net.minecraft.init.Blocks.FURNACE).getDefaultState()
                .withProperty(legacyconnector.v1_12_2.net.minecraft.block.BlockFurnace.FACING, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.NORTH);
    }

    @Override
    public Type getType() {
        return Type.FURNACE;
    }
}
