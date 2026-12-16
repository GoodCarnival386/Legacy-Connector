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
}
