package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * 1.16 entity, effect and math members that later versions renamed, reshaped or dropped (forward stage A1), and the constants that 1.17's new
 * parameters get when a 1.16 call has none to give.
 */
public final class Entities1165 {
    private Entities1165() {}

    /** No player: the new player parameter of a 1.17 method a 1.16 caller had none for ({@code BucketItem.checkExtraContent}). */
    public static Player noPlayer() {
        return null;
    }

    /** No entity: the source of an effect a 1.16 caller added or updated ({@code onEffectAdded}, {@code onEffectUpdated}). */
    public static Entity noEntity() {
        return null;
    }

    /** The fish bucket's empty sound: Forge 36's {@code FishBucketItem} played it; 1.17's {@code MobBucketItem} takes it as a parameter. */
    public static java.util.function.Supplier<SoundEvent> fishSound() {
        return () -> SoundEvents.BUCKET_EMPTY_FISH;
    }

    /** {@code entity.setPosAndOldPos(x, y, z)}: the position, and the previous tick's positions set to it (no interpolation). */
    public static void setPosAndOldPos(Entity entity, double x, double y, double z) {
        entity.setPos(x, y, z);
        entity.xo = x;
        entity.yo = y;
        entity.zo = z;
        entity.xOld = x;
        entity.yOld = y;
        entity.zOld = z;
    }

    /** {@code entity.getAllSlots()}: a living entity's hand and armour stacks; 1.17 moved the method down to {@code LivingEntity}. */
    public static Iterable<ItemStack> getAllSlots(Entity entity) {
        return entity instanceof LivingEntity living ? living.getAllSlots() : List.of();
    }

    /** Forge 36's {@code IForgeEntity.getEntity()} / {@code IForgeEffect.getEffect()}: the object itself. */
    public static Entity self(Entity entity) {
        return entity;
    }

    public static MobEffect self(MobEffect effect) {
        return effect;
    }

    /** {@code entity.canBeRiddenInWater(rider)}: NeoForge asks per fluid type. */
    public static boolean canBeRiddenInWater(Entity entity, Entity rider) {
        return entity.canBeRiddenUnderFluidType(NeoForgeMod.WATER_TYPE.value(), rider);
    }

    /** {@code living.canStandOnFluid(fluid)}: 1.17 asks with the fluid state. */
    public static boolean canStandOnFluid(LivingEntity living, Fluid fluid) {
        return living.canStandOnFluid(fluid.defaultFluidState());
    }

    /** {@code living.hurtDir}: read through the getter. */
    public static float hurtDir(LivingEntity living) {
        return living.getHurtDir();
    }

    /** {@code Player.createPlayerUUID(name)}: the offline player's id, {@code UUIDUtil}'s since 1.19. */
    public static java.util.UUID offlineUuid(String name) {
        return net.minecraft.core.UUIDUtil.createOfflinePlayerUUID(name);
    }

    /** {@code Mth.rotWrap(angle)}: the angle wrapped to [-180, 180) degrees. */
    public static float rotWrap(double angle) {
        while (angle >= 180.0) angle -= 360.0;
        while (angle < -180.0) angle += 360.0;
        return (float) angle;
    }

    /** {@code Mth.average(values)}: the mean of the values. */
    public static double average(long[] values) {
        long sum = 0L;
        for (long v : values) sum += v;
        return (double) sum / (double) values.length;
    }
}
