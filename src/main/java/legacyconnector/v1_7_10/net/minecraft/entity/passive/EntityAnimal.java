package legacyconnector.v1_7_10.net.minecraft.entity.passive;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityAgeable;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.world.entity.LivingEntity;

/** 1.7.10 EntityAnimal: breeding state and the animal's preference for grass. */
public abstract class EntityAnimal extends EntityAgeable implements IAnimals {
    private int inLove;

    public EntityAnimal(World world) {
        super(world);
    }

    /**
     * Minecraft 1.2.5's breeding hook {@code makeChild(mate)}: the loader names a mod's override {@code mcc125$makeChild(EntityAnimal)EntityAnimal}
     * (checked against the translated classes of the corpus); 1.2.5 mods extend the animal class and implement only this.
     */
    public EntityAnimal mcc125$makeChild(EntityAnimal mate) {
        return null;
    }

    /** Breeding goes through the 1.2.5 hook of a mod animal that only has that. */
    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return mate instanceof EntityAnimal animal ? mcc125$makeChild(animal) : null;
    }

    protected EntityAnimal(LivingEntity modern) {
        super(modern);
    }

    public boolean isBreedingItem(ItemStack stack) {
        // a vanilla animal: its own food (pig carrots, chicken seeds, wolf meat, ocelot fish, horse golden food), as 1.7.10's classes answered
        if (mcc$entity instanceof net.minecraft.world.entity.animal.Animal a && !mcc$hosted()) return stack != null && a.isFood(stack.mcc$modern());
        return stack != null && stack.getItem() == Items.wheat;
    }

    public boolean isInLove() {
        if (mcc$entity instanceof net.minecraft.world.entity.animal.Animal a && !mcc$hosted()) return a.isInLove();
        return inLove > 0;
    }

    private EntityPlayer mcc$loveCause;

    /** {@code func_146083_cb} (MCP {@code func_146083_cb}): the player who fed the animal into love mode, or null. */
    public EntityPlayer func_146083_cb() {
        if (mcc$entity instanceof net.minecraft.world.entity.animal.Animal a && !mcc$hosted()) {
            var cause = a.getLoveCause();
            return cause == null ? null : (EntityPlayer) org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge.wrap(cause);
        }
        return mcc$loveCause;
    }

    public void func_146082_f(EntityPlayer player) {
        mcc$loveCause = player;
        if (mcc$entity instanceof net.minecraft.world.entity.animal.Animal a && !mcc$hosted()) {
            a.setInLove(player == null ? null : (net.minecraft.world.entity.player.Player) player.mcc$entity);
            return;
        }
        inLove = 600;
        entityToAttack = null;
        if (mcc$world() != null) mcc$world().setEntityState(this, (byte) 18);
    }

    public void resetInLove() {
        mcc$loveCause = null;
        if (mcc$entity instanceof net.minecraft.world.entity.animal.Animal a && !mcc$hosted()) a.resetLove();
        inLove = 0;
    }

    public boolean canMateWith(EntityAnimal other) {
        // a vanilla animal's view: the modern animal's own rules (a wolf tamed and standing, horses tamed and adult, cats of one owner...)
        if (other != null && mcc$entity instanceof net.minecraft.world.entity.animal.Animal a && !mcc$hosted()
                && other.mcc$entity instanceof net.minecraft.world.entity.animal.Animal b) return a.canMate(b);
        return other != this && other.getClass() == getClass() && isInLove() && other.isInLove();
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (getGrowingAge() != 0) inLove = 0;
        if (inLove > 0) {
            --inLove;
            if (inLove % 10 == 0 && mcc$world() != null) {
                mcc$world().spawnParticle("heart", mcc$x() + (rand.nextFloat() * 2.0F - 1.0F) * mcc$get$width(this) * 0.5D, mcc$y() + 0.5D + rand.nextFloat() * mcc$get$height(this),
                        mcc$z() + (rand.nextFloat() * 2.0F - 1.0F) * mcc$get$width(this) * 0.5D, rand.nextGaussian() * 0.02D, rand.nextGaussian() * 0.02D, rand.nextGaussian() * 0.02D);
            }
        }
    }

    /** Feeding the breeding item puts an adult in love; a young one takes none (that came with 1.8). */
    @Override
    protected boolean interact(EntityPlayer player) {
        var held = player == null ? null : player.inventory.getCurrentItem();
        if (mcc$hosted() && held != null && isBreedingItem(held) && getGrowingAge() == 0 && inLove <= 0) {
            mcc$useOne(player, held);
            func_146082_f(player);
            return true;
        }
        return super.interact(player);
    }

    /** Hurt, it runs (with the old AI for three seconds, three times as fast) and forgets its target and its love. */
    @Override
    public boolean attackEntityFrom(legacyconnector.v1_7_10.net.minecraft.util.DamageSource source, float amount) {
        if (!mcc$hosted()) return super.attackEntityFrom(source, amount);
        if (isEntityInvulnerable()) return false;
        fleeingTick = 60;
        if (!isAIEnabled() && !legacyconnector.v1_6_4.net.minecraft.util.Ids.before16(getClass())) {
            var speed = getEntityAttribute(legacyconnector.v1_7_10.net.minecraft.entity.SharedMonsterAttributes.movementSpeed);
            if (speed.getModifier(field_110179_h) == null) speed.applyModifier(field_110181_i);
        }
        entityToAttack = null;
        inLove = 0;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state == 18 && mcc$world() != null) {
            for (int i = 0; i < 7; i++) {
                mcc$world().spawnParticle("heart", mcc$x() + (rand.nextFloat() * 2.0F - 1.0F) * mcc$get$width(this), mcc$y() + 0.5D + rand.nextFloat() * mcc$get$height(this),
                        mcc$z() + (rand.nextFloat() * 2.0F - 1.0F) * mcc$get$width(this), rand.nextGaussian() * 0.02D, rand.nextGaussian() * 0.02D, rand.nextGaussian() * 0.02D);
            }
        } else {
            super.handleHealthUpdate(state);
        }
    }

    /** On grass, in a light above 8 (without the night taken off). */
    @Override
    public boolean getCanSpawnHere() {
        var w = mcc$world();
        if (mcc$entity == null || w == null) return true;
        int x = net.minecraft.util.Mth.floor(mcc$x()), y = net.minecraft.util.Mth.floor(mcc$entity.getBoundingBox().minY), z = net.minecraft.util.Mth.floor(mcc$z());
        return w.getBlock(x, y - 1, z) == legacyconnector.v1_7_10.net.minecraft.init.Blocks.grass && w.getFullBlockLightValue(x, y, z) > 8 && super.getCanSpawnHere();
    }

    @Override
    public float getBlockPathWeight(int x, int y, int z) {
        var w = mcc$world();
        if (w == null) return 0.0F;
        return w.getBlock(x, y - 1, z) == legacyconnector.v1_7_10.net.minecraft.init.Blocks.grass ? 10.0F : w.getLightBrightness(x, y, z) - 0.5F;
    }

    @Override
    public int getTalkInterval() {
        return 120;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return 1 + getRNG().nextInt(3);
    }

    public void setInLove(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player) {
        func_146082_f(player);
    }

    /** 1.0 and 1.1 {@code getDelay} of an animal: below zero a baby, above zero the wait until it breeds again (1.2: {@code getGrowingAge}). */
    public int mcc125$getAge() {
        return getGrowingAge();
    }

    public void mcc125$setAge(int age) {
        setGrowingAge(age);
    }

    @Override
    public void writeEntityToNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (mcc$keepsOwn(tag)) return;
        tag.setInteger("InLove", mcc$entity instanceof net.minecraft.world.entity.animal.Animal a && !mcc$hosted() ? a.getInLoveTime() : inLove);
    }

    @Override
    public void readEntityFromNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (mcc$keepsOwn(tag, "InLove")) return;
        if (mcc$entity instanceof net.minecraft.world.entity.animal.Animal a && !mcc$hosted()) a.setInLoveTime(tag.getInteger("InLove"));
        else inLove = tag.getInteger("InLove");
    }
}
