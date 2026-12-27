package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockBed;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityOcelot;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityChest;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A tamed cat walks to the closest chest nobody has open, lit furnace or foot of a bed within eight blocks at its own height, and sits on it for a while. */
public class EntityAIOcelotSit extends EntityAIBase {
    private final EntityOcelot field_151493_a;
    private final double field_151491_b;
    /** Built by a 1.5.2 mod: the speed is the mob's own, not a multiplier of it. */
    private boolean mcc$absolute;
    /** Ticks since it set out, ticks it was away from the place (sitting pays them back), and the most it stays. */
    private int field_151492_c;
    private int field_151489_d;
    private int field_151490_e;
    private int field_151487_f;
    private int field_151488_g;
    private int field_151494_h;

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAIOcelotSit(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityOcelot o, float speed) {
        this(o, (double) speed);
        this.mcc$absolute = true;
    }

    public EntityAIOcelotSit(EntityOcelot ocelot, double speed) {
        this.field_151493_a = ocelot;
        this.field_151491_b = speed;
        setMutexBits(5);
    }

    @Override
    public boolean shouldExecute() {
        return field_151493_a.isTamed() && !field_151493_a.isSitting() && field_151493_a.getRNG().nextDouble() <= 0.006500000134110451D && func_151485_f();
    }

    @Override
    public boolean continueExecuting() {
        return field_151492_c <= field_151490_e && field_151489_d <= 60 && func_151486_a(field_151493_a.mcc$world(), field_151487_f, field_151488_g, field_151494_h);
    }

    @Override
    public void startExecuting() {
        walk();
        field_151492_c = 0;
        field_151489_d = 0;
        var random = field_151493_a.getRNG();
        field_151490_e = random.nextInt(random.nextInt(1200) + 1200) + 1200;
        field_151493_a.getAISit().setSitting(false);
    }

    @Override
    public void resetTask() {
        field_151493_a.setSitting(false);
    }

    @Override
    public void updateTask() {
        ++field_151492_c;
        field_151493_a.getAISit().setSitting(false);
        if (field_151493_a.getDistanceSq(field_151487_f, field_151488_g + 1, field_151494_h) > 1.0D) {
            field_151493_a.setSitting(false);
            walk();
            ++field_151489_d;
        } else if (!field_151493_a.isSitting()) {
            field_151493_a.setSitting(true);
        } else {
            --field_151489_d;
        }
    }

    private void walk() {
        field_151493_a.getNavigator().tryMoveToXYZ(field_151487_f + 0.5D, field_151488_g + 1, field_151494_h + 0.5D,
                mcc$pace(field_151493_a, field_151491_b, mcc$absolute));
    }

    /** Finds the closest place, with air above it. */
    private boolean func_151485_f() {
        World world = field_151493_a.mcc$world();
        double px = Entity.mcc$get$posX(field_151493_a), pz = Entity.mcc$get$posZ(field_151493_a);
        int y = (int) Entity.mcc$get$posY(field_151493_a);
        double closest = 2.147483647E9D;
        for (int x = (int) px - 8; x < px + 8.0D; ++x) {
            for (int z = (int) pz - 8; z < pz + 8.0D; ++z) {
                if (!func_151486_a(world, x, y, z) || !world.isAirBlock(x, y + 1, z)) continue;
                double distance = field_151493_a.getDistanceSq(x, y, z);
                if (distance >= closest) continue;
                field_151487_f = x;
                field_151488_g = y;
                field_151494_h = z;
                closest = distance;
            }
        }
        return closest < 2.147483647E9D;
    }

    protected boolean func_151486_a(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block == Blocks.chest) return world.getTileEntity(x, y, z) instanceof TileEntityChest chest && mcc$users(world, chest, x, y, z) < 1;
        if (block == Blocks.lit_furnace) return true;
        return block == Blocks.bed && !BlockBed.isBlockHeadOfBed(world.getBlockMetadata(x, y, z));
    }

    /** The game's own chest counts who has it open itself; its view here does not hear of it. */
    private static int mcc$users(World world, TileEntityChest chest, int x, int y, int z) {
        var blocks = world.mcc$blockGetter();
        int game = blocks == null ? 0 : net.minecraft.world.level.block.entity.ChestBlockEntity.getOpenCount(blocks, new net.minecraft.core.BlockPos(x, y, z));
        return Math.max(game, chest.numPlayersUsing);
    }
}
