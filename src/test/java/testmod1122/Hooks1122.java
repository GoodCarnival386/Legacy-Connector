package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityFishHook;
import legacyconnector.v1_12_2.net.minecraft.item.ItemFishingRod;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.server.level.ServerPlayer;

/** A mod's own fishing hook, and somebody who holds a rod. */
public final class Hooks1122 {
    private Hooks1122() {}

    public static class Hook extends EntityFishHook {
        public Hook(World world) {
            super(world, null);
        }

        public Hook by(EntityPlayer angler) {
            mcc$set$angler(this, angler);
            EntityPlayer.mcc$set$fishEntity(angler, this);
            shoot();
            return this;
        }
    }

    public static class Angler extends EntityPlayerMP {
        public ItemStack held;

        public Angler(ServerPlayer modern) {
            super(modern);
        }

        public Angler with(ItemFishingRod rod) {
            held = new ItemStack(rod);
            return this;
        }

        @Override
        public ItemStack getHeldItemMainhand() {
            return held;
        }

        @Override
        public ItemStack getHeldItemOffhand() {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean isEntityAlive() {
            return true;
        }

        @Override
        public float getEyeHeight() {
            return 1.62F;
        }
    }
}
