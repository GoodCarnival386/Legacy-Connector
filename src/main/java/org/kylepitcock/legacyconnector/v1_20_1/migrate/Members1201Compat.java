package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.OptionalInt;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.level.saveddata.maps.MapId;

/**
 * Game members of 1.20.1 that 1.21.1 dropped or changed, called by mods through their own subclasses (mc-calls.tsv rows of the 2026-12-15 member audit).
 * Each helper does what the 1.20.1 member did, on the 1.21.1 state it now lives in.
 */
public final class Members1201Compat {
    private Members1201Compat() {}

    /** The 1.20.1 {@code lootTable} field of a minecart or boat with a chest (a {@code ResourceLocation}; 1.21.1 keeps a loot table key). */
    public static ResourceLocation containerLootTable(ContainerEntity entity) {
        ResourceKey<?> key = entity.getLootTable();
        return key == null ? null : key.location();
    }

    /** A write of that field: the key of the same id. The seed is left alone, as the field write did. */
    public static void setContainerLootTable(ContainerEntity entity, ResourceLocation id) {
        entity.setLootTable(id == null ? null : ResourceKey.create(Registries.LOOT_TABLE, id));
    }

    /** 1.20.1 {@code ContainerEntity.addChestVehicleSaveData(tag)}: 1.21.1 also wants the registries, the entity's own. */
    public static void addChestVehicleSaveData(ContainerEntity entity, CompoundTag tag) {
        entity.addChestVehicleSaveData(tag, ((Entity) entity).registryAccess());
    }

    /** 1.20.1 {@code ContainerEntity.readChestVehicleSaveData(tag)}. */
    public static void readChestVehicleSaveData(ContainerEntity entity, CompoundTag tag) {
        entity.readChestVehicleSaveData(tag, ((Entity) entity).registryAccess());
    }

    /** 1.20.1 {@code ItemFrame.getFramedMapId()}: the map id of the framed item, if it is a map. */
    public static OptionalInt framedMapId(ItemFrame frame) {
        MapId id = frame.getFramedMapId(frame.getItem());
        return id == null ? OptionalInt.empty() : OptionalInt.of(id.id());
    }

    /**
     * 1.20.1 {@code Mob.getPerceivedTargetDistanceSquareForMeleeAttack(target)}: the larger of the squared distances to the target and to its position
     * (the same measure {@link LegacyMeleeAttackGoal} hands its 1.20.1 attack check).
     */
    public static double perceivedTargetDistanceSquareForMeleeAttack(Mob mob, LivingEntity target) {
        return Math.max(mob.distanceToSqr(target), mob.distanceToSqr(target.position()));
    }

    /**
     * 1.20.1 {@code Entity.getNameTagOffsetY()}: the height of the name tag over the entity's feet. 1.21.1 renders it at the NAME_TAG attachment plus 0.5
     * (the attachment is the entity's height unless the type sets another), which is 1.20.1's {@code getBbHeight() + 0.5}.
     */
    public static float nameTagOffsetY(Entity entity) {
        net.minecraft.world.phys.Vec3 at = entity.getAttachments().getNullable(net.minecraft.world.entity.EntityAttachment.NAME_TAG, 0, entity.getYRot());
        return (at == null ? entity.getBbHeight() : (float) at.y) + 0.5F;
    }

    /** 1.20.1 {@code CrossbowItem.getPowerForTime(useTime, stack)}: the share of the charge time used, at most 1. */
    public static float crossbowPowerForTime(int useTime, net.minecraft.world.item.ItemStack stack) {
        int duration = Round4Compat.crossbowChargeDuration(stack);
        float f = duration <= 0 ? 1.0F : (float) useTime / (float) duration;
        return Math.min(f, 1.0F);
    }

    /**
     * 1.20.1's static {@code CrossbowItem.performShooting(level, shooter, hand, crossbow, velocity, inaccuracy)}: fires the charged projectiles and empties
     * the crossbow, which 1.21.1's instance method of the crossbow's item does (no target, as the 1.20.1 player path had none).
     */
    public static void performCrossbowShooting(net.minecraft.world.level.Level level, LivingEntity shooter, net.minecraft.world.InteractionHand hand,
            net.minecraft.world.item.ItemStack crossbow, float velocity, float inaccuracy) {
        net.minecraft.world.item.CrossbowItem item = crossbow.getItem() instanceof net.minecraft.world.item.CrossbowItem c ? c
                : (net.minecraft.world.item.CrossbowItem) net.minecraft.world.item.Items.CROSSBOW;
        item.performShooting(level, shooter, hand, crossbow, velocity, inaccuracy, null);
    }

    /**
     * 1.20.1 (Forge) {@code Mob.maybeDisableShield(player, attackerItem, playerItem)}: an item that can disable the shield the player blocks with does so
     * with a chance of 25% plus 5% per efficiency level of the mob's main hand item; the shield cools down for 100 ticks.
     */
    public static void maybeDisableShield(Mob mob, net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack attackerItem,
            net.minecraft.world.item.ItemStack playerItem) {
        if (attackerItem.isEmpty() || playerItem.isEmpty()) return;
        if (!attackerItem.canDisableShield(playerItem, player, mob) || !playerItem.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHIELD_BLOCK)) return;
        int efficiency = 0;
        for (var entry : mob.getMainHandItem().getEnchantments().entrySet()) {
            if (entry.getKey().is(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY)) efficiency = entry.getIntValue();
        }
        if (mob.getRandom().nextFloat() < 0.25F + efficiency * 0.05F) {
            player.getCooldowns().addCooldown(playerItem.getItem(), 100);
            mob.level().broadcastEntityEvent(player, (byte) 30);
        }
    }

    /**
     * 1.20.1 {@code ThrowableProjectile.getGravity()} called on a projectile (not as a super call): 1.21.1's gravity, which is the projectile's default
     * gravity (a mod's own 1.20.1 override answers it through the bridge) unless the projectile has no gravity, where it is 0 (1.20.1 answered the default
     * and the tick skipped it).
     */
    public static float throwableGravity(net.minecraft.world.entity.projectile.ThrowableProjectile projectile) {
        return (float) projectile.getGravity();
    }
}
