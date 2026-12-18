package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;

/**
 * Minecraft 1.16 and Forge 36 members that many 1.16.5 jars still name and 1.21.1 dropped or reshaped (the tooling lane's ranking of blocking symbols,
 * 2026-12-18). Rows: {@code forward/1.16.5/mc-calls.tsv}, block "link gaps".
 */
public final class LinkGaps1165 {
    private LinkGaps1165() {}

    // ---- Forge's HitResult.subHit / hitInfo (NeoForge dropped both): kept per result object ----------------------------------------------------

    private static final Map<HitResult, Integer> SUB_HITS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<HitResult, Object> HIT_INFOS = Collections.synchronizedMap(new WeakHashMap<>());

    /** {@code hit.subHit}: the part of a multi-part block the ray hit; Forge's default -1. */
    public static int subHit(HitResult hit) {
        Integer v = SUB_HITS.get(hit);
        return v == null ? -1 : v;
    }

    public static void setSubHit(HitResult hit, int value) {
        SUB_HITS.put(hit, value);
    }

    /** {@code hit.hitInfo}: whatever the mod attached to the result (a part, a cuboid); null by default. */
    public static Object hitInfo(HitResult hit) {
        return HIT_INFOS.get(hit);
    }

    public static void setHitInfo(HitResult hit, Object value) {
        if (value == null) HIT_INFOS.remove(hit);
        else HIT_INFOS.put(hit, value);
    }

    // ---- entities ----------------------------------------------------------------------------------------------------------------------------

    /** The explosion power of 1.16's {@code new LargeFireball(level, owner, ax, ay, az)} (the field's default; 1.19 made it a constructor argument). */
    public static int fireballPower(Level level) {
        return 1;
    }

    /** {@code fallingBlock.setHurtsEntities(true)}: 1.16's damage (2 per block fallen, at most 40); false stops the damage. */
    public static void setHurtsEntities(FallingBlockEntity entity, boolean hurts) {
        if (hurts) entity.setHurtsEntities(2.0F, 40);
        else entity.hurtEntities = false;
    }

    /** {@code painting.motive} (1.19 made it a registry holder). */
    public static PaintingVariant motive(Painting painting) {
        return painting.getVariant().value();
    }

    public static void setMotive(Painting painting, PaintingVariant variant) {
        if (variant == null) return;
        Holder<PaintingVariant> holder = painting.level().registryAccess().registryOrThrow(Registries.PAINTING_VARIANT).wrapAsHolder(variant);
        painting.setVariant(holder);
    }

    /** Forge 36's {@code ForgeHooks.canEntitySpawn(...)}: the position check event as -1 (deny), 0 (default) or 1 (allow). */
    public static int canEntitySpawn(Mob mob, LevelAccessor level, double x, double y, double z, BaseSpawner spawner, MobSpawnType type) {
        return switch (Events1165.canEntitySpawn(mob, level, x, y, z, spawner, type)) {
            case ALLOW -> 1;
            case DENY -> -1;
            default -> 0;
        };
    }

    // ---- network, shapes, maps, menus --------------------------------------------------------------------------------------------------------

    /** {@code new ClientboundSoundPacket(sound, source, x, y, z, volume, pitch)}: 1.19 added the random seed the client plays the sound with. */
    public static ClientboundSoundPacket soundPacket(SoundEvent sound, SoundSource source, double x, double y, double z, float volume, float pitch) {
        return org.kylepitcock.legacyconnector.v1_19_2.migrate.Common1192.soundPacket(sound, source, x, y, z, volume, pitch,
                java.util.concurrent.ThreadLocalRandom.current().nextLong());
    }

    /** 1.16's {@code AABB.ofSize(x, y, z)}: a box of that size around the origin (1.17 added the center). */
    public static AABB aabbOfSize(double x, double y, double z) {
        return new AABB(-x / 2, -y / 2, -z / 2, x / 2, y / 2, z / 2);
    }

    /** 1.16's {@code shape.setFull(x, y, z, full, updateBounds)}: 1.17 kept only {@code fill}; clearing a cell clears the bit set's bit. */
    public static void setFull(DiscreteVoxelShape shape, int x, int y, int z, boolean full, boolean updateBounds) {
        if (full) shape.fill(x, y, z);
        else if (shape instanceof BitSetDiscreteVoxelShape bits) bits.storage.clear(bits.getIndex(x, y, z));
    }

    /**
     * 1.16's {@code MapItem.getOrCreateSavedData(stack, level)}: the map's data; a map item without any gets a new map at the world spawn (scale 3,
     * as 1.16 did) on the server. 1.17 kept only {@code getSavedData}.
     */
    public static MapItemSavedData getOrCreateSavedData(ItemStack stack, Level level) {
        MapItemSavedData data = MapItem.getSavedData(stack, level);
        if (data == null && !level.isClientSide) {
            var spawn = level.getSharedSpawnPos();
            ItemStack fresh = MapItem.create(level, spawn.getX(), spawn.getZ(), (byte) 3, false, false);
            stack.set(DataComponents.MAP_ID, fresh.get(DataComponents.MAP_ID));
            data = MapItem.getSavedData(stack, level);
        }
        return data;
    }

    /** {@code craftingContainer.items} (1.16's {@code CraftingInventory.stackList}): the live list of a vanilla grid, else a copy of the items. */
    public static NonNullList<ItemStack> craftingItems(CraftingContainer container) {
        if (container instanceof TransientCraftingContainer t) return t.items;
        NonNullList<ItemStack> out = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < out.size(); i++) out.set(i, container.getItem(i));
        return out;
    }
}
