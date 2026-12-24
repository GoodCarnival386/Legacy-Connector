package legacyconnector.v1_12_2.net.minecraft.entity.passive;

import static org.kylebeep.legacyconnector.v1_12_2.entity.Sounds1122.legacy;

import legacyconnector.v1_12_2.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.sounds.SoundEvents;

/** 1.12.2 horse: coat colour and markings packed in one variant number (colour + markings * 256). */
public class EntityHorse extends AbstractHorse {
    public EntityHorse(World world) {
        super(world);
        setSize(1.3964844F, 1.6F);
    }

    protected EntityHorse(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    protected net.minecraft.world.entity.animal.horse.Horse mcc$self() {
        return mcc$entity instanceof net.minecraft.world.entity.animal.horse.Horse m ? m : null;
    }

    private static final DataParameter<Integer> HORSE_VARIANT = EntityDataManager.createKey(EntityHorse.class, DataSerializers.VARINT);

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(HORSE_VARIANT, 0);
    }

    public void setHorseVariant(int variant) {
        var h = mcc$self();
        if (h != null && !mcc$hosted()) {
            var tag = new net.minecraft.nbt.CompoundTag();
            h.saveWithoutId(tag);
            tag.putInt("Variant", variant);
            h.load(tag);
            return;
        }
        dataManager.set(HORSE_VARIANT, variant);
    }

    public int getHorseVariant() {
        var h = mcc$self();
        if (h != null && !mcc$hosted()) return h.getVariant().getId() & 255 | h.getMarkings().getId() << 8 & 65280;
        Integer v = dataManager.get(HORSE_VARIANT);
        return v == null ? 0 : v;
    }

    private static final String[] HORSE_BASE_TEXTURES = {"textures/entity/horse/horse_white.png", "textures/entity/horse/horse_creamy.png",
            "textures/entity/horse/horse_chestnut.png", "textures/entity/horse/horse_brown.png", "textures/entity/horse/horse_black.png",
            "textures/entity/horse/horse_gray.png", "textures/entity/horse/horse_darkbrown.png"};
    private static final String[] HORSE_MARKING_TEXTURES = {null, "textures/entity/horse/horse_markings_white.png", "textures/entity/horse/horse_markings_whitefield.png",
            "textures/entity/horse/horse_markings_whitedots.png", "textures/entity/horse/horse_markings_blackdots.png"};

    /** The texture layers of the horse's coat: base, markings (null for none) and armor (null for none), as resource paths. */
    /** The kind of armor the horse wears (NONE without). */
    public HorseArmorType getHorseArmorType() {
        var armor = HorseArmorType.getByItemStack(getItemStackFromSlot(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.CHEST));
        return armor == null ? HorseArmorType.NONE : armor;
    }

    /** 1.8 (client): whether the variant's colour and markings have textures. */
    public boolean hasTexture() {
        int v = getHorseVariant();
        return (v & 255) < HORSE_BASE_TEXTURES.length && ((v & 65280) >> 8) < HORSE_MARKING_TEXTURES.length;
    }

    public String[] getVariantTexturePaths() {
        int v = getHorseVariant();
        String[] paths = new String[3];
        paths[0] = HORSE_BASE_TEXTURES[(v & 255) % HORSE_BASE_TEXTURES.length];
        paths[1] = HORSE_MARKING_TEXTURES[((v & 65280) >> 8) % HORSE_MARKING_TEXTURES.length];
        var armor = HorseArmorType.getByItemStack(getItemStackFromSlot(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.CHEST));
        paths[2] = armor == null || armor == HorseArmorType.NONE ? null : armor.getTextureName();
        return paths;
    }

    @Override
    public boolean wearsArmor() {
        return true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (mcc$self() != null && !mcc$hosted() && mcc$ownTag(tag)) return;
        tag.setInteger("Variant", getHorseVariant());
        var armor = mcc$chestSlot(1);
        if (!armor.isEmpty()) tag.setTag("ArmorItem", armor.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public boolean isArmor(legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
        return HorseArmorType.isHorseArmor(stack);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (mcc$self() != null && !mcc$hosted() && mcc$ownTag(tag)) return;
        setHorseVariant(tag.getInteger("Variant"));
        if (tag.hasKey("ArmorItem", 10)) {
            var armor = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(tag.getCompoundTag("ArmorItem"));
            if (!armor.isEmpty() && isArmor(armor)) mcc$chestSlot(1, armor);
        }
        updateHorseSlots();
    }

    /** Puts a stack in the armor slot (the horse's second inventory slot); a vanilla horse wears it as its body armor. */
    public void setHorseArmorStack(legacyconnector.v1_12_2.net.minecraft.item.ItemStack itemStackIn) {
        if (horseChest != null && horseChest.getSizeInventory() > 1) horseChest.setInventorySlotContents(1, itemStackIn);
        var h = mcc$self();
        if (h != null && !mcc$hosted()) h.setBodyArmorItem(org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(itemStackIn));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return legacy(SoundEvents.HORSE_AMBIENT);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return legacy(SoundEvents.HORSE_HURT);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return legacy(SoundEvents.HORSE_DEATH);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.entity.EntityAgeable createChild(legacyconnector.v1_12_2.net.minecraft.entity.EntityAgeable ageable) {
        return new EntityHorse(mcc$get$world(this));
    }

    @Override
    protected ResourceLocation getLootTable() {
        return new ResourceLocation("minecraft", "entities/horse");
    }

    /**
     * Up to 1.10.2 this class was every horse, donkey, mule and undead horse (the kind was a data value); 1.11 split it. Whether an entity was one
     * then ({@code Horses1102} asks this for {@code instanceof EntityHorse} in jars of those versions). A mod's own horse is what it is.
     */
    public static boolean mcc$isAnyHorse(Object entity) {
        return entity instanceof EntityHorse || entity instanceof AbstractHorse h && !h.mcc$hosted() && h.mcc$horse() != null;
    }

    /** The object a cast to this class gave up to 1.10.2: a donkey or mule as an {@code EntityHorse} on the same modern animal; everything else as it is. */
    public static Object mcc$anyHorse(Object entity) {
        return !(entity instanceof EntityHorse) && mcc$isAnyHorse(entity) ? ((AbstractHorse) entity).mcc$anyHorse() : entity;
    }

    /** A donkey, mule or undead horse as the one class of 1.10.2. What a mod attached to the entity stays with the entity's own view. */
    static final class AnyHorse extends EntityHorse {
        private final AbstractHorse own;

        AnyHorse(AbstractHorse own) {
            super((net.minecraft.world.entity.LivingEntity) own.mcc$entity);
            this.own = own;
            mcc$sync();
        }

        /** Follows the entity (its kind may have been changed: a new modern animal) and its inventory object. */
        void mcc$sync() {
            mcc$entity = own.mcc$entity;
            horseChest = own.horseChest;
        }

        /** The entity's own view. */
        AbstractHorse own() {
            return own;
        }

        @Override
        public boolean hasCapability(legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.Capability<?> capability, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing) {
            return own.hasCapability(capability, facing);
        }

        @Override
        public <T> T getCapability(legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.Capability<T> capability, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing) {
            return own.getCapability(capability, facing);
        }

        /** Only the plain horse shows its coat; the value of the other kinds was 0. */
        @Override
        public int getHorseVariant() {
            return mcc$self() == null ? 0 : super.getHorseVariant();
        }

        /** Only a horse has a coat; donkeys, mules and the undead ones have no such field any more, and the value is dropped. */
        @Override
        public void setHorseVariant(int variant) {
            if (mcc$self() != null) super.setHorseVariant(variant);
        }
    }

    /** The entity's own view behind an {@link #mcc$anyHorse}; any other object as it is. */
    public static Object mcc$ownView(Object horse) {
        return horse instanceof AnyHorse a ? a.own() : horse;
    }
}
