package legacyconnector.v1_12_2.net.minecraft.entity.item;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_12_2.net.minecraft.init.Enchantments;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerPickupXpEvent;
import net.minecraft.world.entity.ExperienceOrb;

/** An experience orb: a view of a modern experience orb (an exact EntityXPOrb a mod constructs is a new modern orb). */
public class EntityXPOrb extends Entity {
    @Deprecated
    public int xpValue;
    @Deprecated
    public int delayBeforeCanPickup;
    @Deprecated
    public int xpOrbAge;
    private int mcc$localValue;
    private int mcc$localDelay;

    public EntityXPOrb(World world, double x, double y, double z, int expValue) {
        super(world);
        setSize(0.5F, 0.5F);
        setPosition(x, y, z);
        mcc$set$rotationYaw(this, (float) (Math.random() * 360.0D));
        mcc$local(expValue);
        if (mcc$entity != null) mcc$entity.setDeltaMovement((Math.random() * 0.2D - 0.1D) * 2.0D, Math.random() * 0.2D * 2.0D, (Math.random() * 0.2D - 0.1D) * 2.0D);
    }

    public EntityXPOrb(World world) {
        super(world);
        setSize(0.25F, 0.25F);
    }

    public EntityXPOrb(ExperienceOrb modern) {
        super(modern);
    }

    /** Phantom: the orb's color cycle counter (the modern orb's tick count, which its renderer cycles on). */
    @Deprecated
    public int xpColor;
    private int mcc$local_xpColor;

    public static int mcc$get$xpColor(EntityXPOrb e) {
        return e.mcc$entity != null ? e.mcc$entity.tickCount : e.mcc$local_xpColor;
    }

    public static void mcc$set$xpColor(EntityXPOrb e, int v) {
        if (e.mcc$entity == null) e.mcc$local_xpColor = v;
    }

    private ExperienceOrb mcc$orb() {
        return mcc$entity instanceof ExperienceOrb o ? o : null;
    }

    private void mcc$local(int value) {
        mcc$localValue = value;
        var o = mcc$orb();
        if (o != null) org.kylebeep.legacyconnector.v1_12_2.entity.OrbAccess1122.setValue(o, value);
    }

    public static int mcc$get$xpValue(EntityXPOrb e) {
        var o = e.mcc$orb();
        return o != null ? o.getValue() : e.mcc$localValue;
    }

    public static void mcc$set$xpValue(EntityXPOrb e, int v) {
        e.mcc$local(v);
    }

    public static int mcc$get$delayBeforeCanPickup(EntityXPOrb e) {
        return e.mcc$orb() instanceof org.kylebeep.legacyconnector.v1_12_2.entity.XpOrbDelay1122 d ? d.legacyconnector$pickupDelay() : e.mcc$localDelay;
    }

    public static void mcc$set$delayBeforeCanPickup(EntityXPOrb e, int v) {
        if (e.mcc$orb() instanceof org.kylebeep.legacyconnector.v1_12_2.entity.XpOrbDelay1122 d) d.legacyconnector$setPickupDelay(v);
        else e.mcc$localDelay = v;
    }

    public static int mcc$get$xpOrbAge(EntityXPOrb e) {
        return e.mcc$orb() != null ? MCC$AGE.getInt(e.mcc$orb()) : mcc$get$ticksExisted(e) + e.mcc$localAge;
    }

    public static void mcc$set$xpOrbAge(EntityXPOrb e, int v) {
        if (e.mcc$orb() != null) MCC$AGE.set(e.mcc$orb(), v);
        else e.mcc$localAge = v - mcc$get$ticksExisted(e);
    }

    public int getXpValue() {
        return mcc$get$xpValue(this);
    }

    public int getTextureByXP() {
        return mcc$orb() != null ? mcc$orb().getIcon() : 0;
    }

    public static int getXPSplit(int expValue) {
        return ExperienceOrb.getExperienceValue(expValue);
    }

    @Override
    public boolean canBeAttackedWithItem() {
        return false;
    }

    /** A touching player takes the orb: the modern orb's own for a view (its delay, Mending and the event included), 1.12's for a mod's orb. */
    @Override
    public void onCollideWithPlayer(EntityPlayer player) {
        var orb = mcc$orb();
        if (orb != null) {
            if (player != null && player.mcc$player() != null) orb.playerTouch(player.mcc$player());
            return;
        }
        if (mcc$get$world(this).isRemote || mcc$get$delayBeforeCanPickup(this) != 0 || EntityPlayer.mcc$get$xpCooldown(player) != 0) return;
        if (MinecraftForge.EVENT_BUS.post(new PlayerPickupXpEvent(player, this))) return;
        EntityPlayer.mcc$set$xpCooldown(player, 2);
        player.onItemPickup(this, 1);
        ItemStack mending = EnchantmentHelper.getEnchantedItem(Enchantments.MENDING, player);
        if (!mending.isEmpty() && mending.isItemDamaged()) {
            mcc$set$xpValue(this, mcc$mend(mending, mcc$get$xpValue(this)));
        }
        if (mcc$get$xpValue(this) > 0) player.addExperience(mcc$get$xpValue(this));
        setDead();
    }

    /** Repairs with the experience and says what is left of it. */
    static int mcc$mend(ItemStack mending, int xp) {
        float ratio = mending.getItem().getXpRepairRatio(mending);
        int repaired = Math.min(roundAverage(xp * ratio), mending.getItemDamage());
        mending.setItemDamage(mending.getItemDamage() - repaired);
        return xp - roundAverage(repaired / ratio);
    }

    /** Rounds down, or up as often as the fraction says. */
    private static int roundAverage(float value) {
        double whole = Math.floor(value);
        return (int) whole + (Math.random() < value - whole ? 1 : 0);
    }

    /** Half of full block light more than where it is. */
    @Override
    public int getBrightnessForRender() {
        int light = super.getBrightnessForRender();
        return Math.min((light & 255) + 120, 240) | (light >> 16 & 255) << 16;
    }

    private static final org.kylebeep.legacyconnector.v1_12_2.entity.ModernField1122 MCC$AGE = new org.kylebeep.legacyconnector.v1_12_2.entity.ModernField1122(ExperienceOrb.class, "age");
    private int xpOrbHealth = 5;
    private int mcc$localAge;

    @Override
    public void writeEntityToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        if (mcc$orb() != null && mcc$ownTag(tag)) return;
        if (mcc$orb() != null) mcc$writeKept(tag, "Health");
        else tag.setShort("Health", (short) xpOrbHealth);
        tag.setShort("Age", (short) mcc$get$xpOrbAge(this));
        tag.setShort("Value", (short) mcc$get$xpValue(this));
    }

    @Override
    public void readEntityFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        if (mcc$orb() != null && mcc$ownTag(tag)) return;
        xpOrbHealth = tag.getShort("Health");
        if (mcc$orb() != null) mcc$readKept(tag, "Health");
        mcc$set$xpOrbAge(this, tag.getShort("Age"));
        mcc$set$xpValue(this, tag.getShort("Value"));
    }
}
