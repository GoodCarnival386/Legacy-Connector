package legacyconnector.v1_7_10.net.minecraft.entity.projectile;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.potion.Potion;
import legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_7_10.net.minecraft.util.MovingObjectPosition;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A thrown splash potion: everything alive within four blocks of where it breaks gets its effects, weaker and shorter with the distance. */
public class EntityPotion extends EntityThrowable {
    private ItemStack potionDamage;

    public EntityPotion(World world) {
        super(world);
    }

    public EntityPotion(World world, EntityLivingBase thrower, int damage) {
        this(world, thrower, new ItemStack(legacyconnector.v1_7_10.net.minecraft.init.Items.potionitem, 1, damage));
    }

    public EntityPotion(World world, EntityLivingBase thrower, ItemStack stack) {
        super(world, thrower);
        this.potionDamage = stack;
    }

    public EntityPotion(World world, double x, double y, double z, int damage) {
        this(world, x, y, z, new ItemStack(legacyconnector.v1_7_10.net.minecraft.init.Items.potionitem, 1, damage));
    }

    public EntityPotion(World world, double x, double y, double z, ItemStack stack) {
        super(world, x, y, z);
        this.potionDamage = stack;
    }

    @Override
    protected float getGravityVelocity() {
        return 0.05F;
    }

    @Override
    protected float func_70182_d() {
        return 0.5F;
    }

    @Override
    protected float func_70183_g() {
        return -20.0F;
    }

    public int getPotionDamage() {
        return potionDamage == null ? 0 : potionDamage.getItemDamage();
    }

    public void setPotionDamage(int damage) {
        if (potionDamage == null) potionDamage = new ItemStack(legacyconnector.v1_7_10.net.minecraft.init.Items.potionitem, 1, 0);
        potionDamage.setItemDamage(damage);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("Potion", 10)) potionDamage = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Potion"));
        else setPotionDamage(tag.getInteger("potionValue"));
        if (potionDamage == null) setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (potionDamage != null) tag.setTag("Potion", potionDamage.writeToNBT(new NBTTagCompound()));
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        World world = mcc$world();
        if (world.isRemote) return;
        java.util.List<PotionEffect> effects = legacyconnector.v1_7_10.net.minecraft.init.Items.potionitem.getEffects(potionDamage);
        if (effects != null && !effects.isEmpty()) {
            java.util.List<?> near = world.getEntitiesWithinAABB(EntityLivingBase.class, mcc$get$boundingBox(this).expand(4.0D, 2.0D, 4.0D));
            for (Object o : near) {
                EntityLivingBase living = (EntityLivingBase) o;
                double distance = getDistanceSqToEntity(living);
                if (distance >= 16.0D) continue;
                double strength = living == hit.entityHit ? 1.0D : 1.0D - Math.sqrt(distance) / 4.0D;
                for (PotionEffect effect : effects) {
                    int id = effect.getPotionID();
                    Potion potion = id >= 0 && id < Potion.potionTypes.length ? Potion.potionTypes[id] : null;
                    if (potion == null) continue;
                    if (potion.isInstant()) {
                        potion.affectEntity(getThrower(), living, effect.getAmplifier(), strength);
                    } else {
                        int duration = (int) (strength * effect.getDuration() + 0.5D);
                        if (duration > 20) living.addPotionEffect(new PotionEffect(id, duration, effect.getAmplifier()));
                    }
                }
            }
        }
        world.playAuxSFX(2002, (int) Math.round(mcc$get$posX(this)), (int) Math.round(mcc$get$posY(this)), (int) Math.round(mcc$get$posZ(this)), getPotionDamage());
        setDead();
    }
}
