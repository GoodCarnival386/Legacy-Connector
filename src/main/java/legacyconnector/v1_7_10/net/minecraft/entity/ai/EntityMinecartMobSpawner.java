package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityMinecart;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.tileentity.MobSpawnerBaseLogic;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/**
 * The spawner minecart. Constructing this exact class makes a vanilla spawner cart, which spawns by the modern spawner logic; a
 * mod's subclass spawns by 1.7.10's.
 */
public class EntityMinecartMobSpawner extends EntityMinecart {
    private final MobSpawnerBaseLogic mobSpawnerLogic = new MobSpawnerBaseLogic() {
        @Override
        public void func_98267_a(int id) {
            World world = getSpawnerWorld();
            if (world != null) world.setEntityState(EntityMinecartMobSpawner.this, (byte) id);
        }

        @Override
        public World getSpawnerWorld() {
            return mcc$world();
        }

        @Override
        public int getSpawnerX() {
            return MathHelper.floor_double(mcc$get$posX(EntityMinecartMobSpawner.this));
        }

        @Override
        public int getSpawnerY() {
            return MathHelper.floor_double(mcc$get$posY(EntityMinecartMobSpawner.this));
        }

        @Override
        public int getSpawnerZ() {
            return MathHelper.floor_double(mcc$get$posZ(EntityMinecartMobSpawner.this));
        }
    };

    public EntityMinecartMobSpawner(World world) {
        super(world);
    }

    public EntityMinecartMobSpawner(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    @Override
    public int getMinecartType() {
        return 4;
    }

    @Override
    public Block getDefaultDisplayTile() {
        return Blocks.mob_spawner;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        // a cart saved before its spawner was kept has no mob to read: it stays at the default one
        if (mcc$hosted() && tag.hasKey("EntityId", 8)) mobSpawnerLogic.readFromNBT(tag);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (mcc$hosted()) mobSpawnerLogic.writeToNBT(tag);
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (mcc$hosted()) mobSpawnerLogic.setDelayToMin(state);
        else super.handleHealthUpdate(state);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (mcc$hosted()) mobSpawnerLogic.updateSpawner();
    }

    /** What it spawns and when. */
    public MobSpawnerBaseLogic func_98039_d() {
        return mobSpawnerLogic;
    }
}
