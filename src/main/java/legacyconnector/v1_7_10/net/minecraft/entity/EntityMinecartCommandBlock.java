package legacyconnector.v1_7_10.net.minecraft.entity;

import io.netty.buffer.ByteBuf;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.command.server.CommandBlockLogic;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityMinecart;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.util.ChunkCoordinates;
import legacyconnector.v1_7_10.net.minecraft.util.IChatComponent;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/**
 * The command block minecart: a powered activator rail runs its command (at most every 4 ticks). Constructing this exact class
 * makes a vanilla command block cart; a mod's subclass runs the command through the legacy command logic.
 */
public class EntityMinecartCommandBlock extends EntityMinecart {
    private final CommandBlockLogic logic = new CommandBlockLogic() {
        @Override
        public void func_145756_e() {
            mcc$tell();
        }

        @Override
        public int func_145751_f() {
            return 1;
        }

        @Override
        public void func_145757_a(ByteBuf buf) {
            buf.writeInt(getEntityId());
        }

        @Override
        public ChunkCoordinates getPlayerCoordinates() {
            return new ChunkCoordinates(MathHelper.floor_double(mcc$get$posX(EntityMinecartCommandBlock.this)),
                    MathHelper.floor_double(mcc$get$posY(EntityMinecartCommandBlock.this) + 0.5D), MathHelper.floor_double(mcc$get$posZ(EntityMinecartCommandBlock.this)));
        }

        @Override
        public World getEntityWorld() {
            return mcc$world();
        }
    };
    private int lastActivation;

    public EntityMinecartCommandBlock(World world) {
        super(world);
    }

    public EntityMinecartCommandBlock(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        logic.readDataFromNBT(tag);
        mcc$tell();
    }

    /** The clients' copy of the command (23) and of its last answer (24). */
    @Override
    protected void entityInit() {
        super.entityInit();
        getDataWatcher().mcc$addSoftObject(23, "");
        getDataWatcher().mcc$addSoftObject(24, "");
    }

    private void mcc$tell() {
        if (!mcc$hosted()) return;
        getDataWatcher().updateObject(23, logic.getCustomName());
        var said = logic.getLastOutput();
        getDataWatcher().updateObject(24, said == null ? "null" : IChatComponent.Serializer.componentToJson(said));
    }

    @Override
    public void func_145781_i(int id) {
        super.func_145781_i(id);
        if (id == 24) {
            try {
                String said = getDataWatcher().getWatchableObjectString(24);
                logic.func_145750_b("null".equals(said) ? null : IChatComponent.Serializer.jsonToComponent(said));
            } catch (RuntimeException e) {
                // an answer that cannot be read: the last one stays, as in 1.7.10
            }
        } else if (id == 23) {
            logic.setCommand(getDataWatcher().getWatchableObjectString(23));
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        logic.writeDataToNBT(tag);
    }

    @Override
    public int getMinecartType() {
        return 6;
    }

    @Override
    public Block getDefaultDisplayTile() {
        return Blocks.command_block;
    }

    /** The cart's command state. */
    public CommandBlockLogic func_145822_e() {
        return logic;
    }

    @Override
    public void onActivatorRailPass(int x, int y, int z, boolean powered) {
        int ticks = mcc$get$ticksExisted(this);
        if (powered && ticks - lastActivation >= 4) {
            logic.func_145755_a(mcc$world());
            lastActivation = ticks;
        }
    }

    /** Only the vanilla cart has a command editing window; a click is taken either way. */
    @Override
    public boolean interactFirst(EntityPlayer player) {
        return true;
    }
}
