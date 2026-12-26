package org.kylebeep.legacyconnector.v1_6_4.bridge;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/**
 * Tile entities of mods for Minecraft 1.2.5 and older in single player. The tile entity that ran was the one that was drawn, so the client builds of these mods
 * send nothing: IndustrialCraft 2's {@code NetworkManager.updateTileEntityField} only calls the tile back, BuildCraft's {@code sendNetworkUpdate} is empty and its
 * {@code getDescriptionPacket} null (both read in the mods). Here the client has a tile entity of its own. It gets the saved data of the server's once, as after
 * loading a chunk, and from then on the server's plain values: numbers, flags, texts, enum constants and stacks, also those of the mod's own objects inside the
 * tile (an engine, a tank). No code of the mod runs for it. Lists and maps are not taken over.
 */
public final class SingleWorldTiles {
    private SingleWorldTiles() {}

    private static final Map<Class<?>, Field[]> FIELDS = new ConcurrentHashMap<>();

    /** Whether the layer has to tell the client about this tile entity: a mod of one world on the integrated server. */
    public static boolean needs(TileEntity tile) {
        if (!Mc125Host.active() || !Mc125Host.singleWorld(tile)) return false;
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server != null && !server.isDedicatedServer();
    }

    /** Takes the values of the server's tile entity over into the client's. */
    public static void copy(TileEntity server, TileEntity client) {
        copy(server, client, Mc125Host::singleWorldType);
    }

    static void copy(Object from, Object to, Predicate<Class<?>> mods) {
        if (from != null && to != null && from != to && from.getClass() == to.getClass()) copy(from, to, mods, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private static void copy(Object from, Object to, Predicate<Class<?>> mods, Set<Object> seen) {
        if (!seen.add(from)) return;
        for (Class<?> c = from.getClass(); c != null && mods.test(c); c = c.getSuperclass()) {
            for (Field f : FIELDS.computeIfAbsent(c, SingleWorldTiles::fields)) {
                try {
                    Object now = f.get(from), was = f.get(to);
                    if (now == was) continue;
                    if (plain(f.getType())) {
                        if (!java.util.Objects.equals(now, was)) f.set(to, now);
                    } else if (f.getType() == ItemStack.class) {
                        if (!ItemStack.areItemStacksEqual((ItemStack) now, (ItemStack) was)) f.set(to, now == null ? null : ((ItemStack) now).copy());
                    } else if (f.getType().isArray()) {
                        copyArray(now, was, f.getType().getComponentType());
                    } else if (now != null && was != null && now.getClass() == was.getClass() && mods.test(now.getClass()) && !shared(now)) {
                        copy(now, was, mods, seen);
                    }
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
    }

    private static void copyArray(Object now, Object was, Class<?> of) {
        if (now == null || was == null) return;
        int n = Array.getLength(now);
        if (n != Array.getLength(was)) return;
        if (of.isPrimitive()) {
            System.arraycopy(now, 0, was, 0, n);
        } else if (of == ItemStack.class) {
            ItemStack[] a = (ItemStack[]) now, b = (ItemStack[]) was;
            for (int i = 0; i < n; i++) if (a[i] != b[i] && !ItemStack.areItemStacksEqual(a[i], b[i])) b[i] = a[i] == null ? null : a[i].copy();
        }
    }

    private static boolean plain(Class<?> type) {
        return type.isPrimitive() || type.isEnum() || type == String.class || Number.class.isAssignableFrom(type) || type == Boolean.class;
    }

    /** Objects with a counterpart of their own on each side, or one for both. */
    private static boolean shared(Object o) {
        return o instanceof TileEntity || o instanceof Entity || o instanceof World || o instanceof Block || o instanceof Item || o instanceof Container;
    }

    private static Field[] fields(Class<?> c) {
        List<Field> out = new ArrayList<>();
        for (Field f : c.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && !Modifier.isFinal(f.getModifiers()) && f.trySetAccessible()) out.add(f);
        }
        return out.toArray(new Field[0]);
    }
}
