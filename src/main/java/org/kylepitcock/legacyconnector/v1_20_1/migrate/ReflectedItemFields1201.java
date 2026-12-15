package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Field;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;

/**
 * {@code Item}'s {@code maxDamage} and {@code maxStackSize} fields, which mods up to 1.20.4 read and wrote by reflection (a durability nerf, a stack
 * size change). 1.20.5 made them default data components. A reflective lookup of either name on {@code Item} gets this class's field of that name;
 * {@code Field.get}/{@code set} in mod code (the loader routes them through {@code Early1201}) read the item's default component and patch it.
 */
public final class ReflectedItemFields1201 {
    /** Stand-in field read and written through {@link #get}/{@link #set}; never holds a value. */
    public int maxDamage;
    /** Stand-in field read and written through {@link #get}/{@link #set}; never holds a value. */
    public int maxStackSize;

    private ReflectedItemFields1201() {}

    /** The stand-in for {@code owner.name}, or null when {@code owner} is not {@code Item} or the name is not one of these fields. */
    public static Field standIn(Class<?> owner, String name) {
        if (owner != Item.class || !("maxDamage".equals(name) || "maxStackSize".equals(name))) return null;
        try {
            return ReflectedItemFields1201.class.getField(name);
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    public static boolean isStandIn(Field field) {
        return field.getDeclaringClass() == ReflectedItemFields1201.class;
    }

    public static Object get(Field field, Object target) {
        Item item = (Item) target;
        return "maxDamage".equals(field.getName()) ? item.components().getOrDefault(DataComponents.MAX_DAMAGE, 0)
                : item.components().getOrDefault(DataComponents.MAX_STACK_SIZE, 64);
    }

    public static void set(Field field, Object target, Object value) {
        Item item = (Item) target;
        int v = ((Number) value).intValue();
        DataComponentPatch.Builder patch = DataComponentPatch.builder();
        if ("maxDamage".equals(field.getName())) {
            // Forge's maxDamage 0 meant not damageable; 1.21's damageable item has max_damage, damage and a stack size of one
            if (v > 0) patch.set(DataComponents.MAX_DAMAGE, v).set(DataComponents.DAMAGE, 0).set(DataComponents.MAX_STACK_SIZE, 1);
            else patch.remove(DataComponents.MAX_DAMAGE).remove(DataComponents.DAMAGE);
        } else {
            patch.set(DataComponents.MAX_STACK_SIZE, Math.max(1, Math.min(99, v)));
        }
        item.modifyDefaultComponentsFrom(patch.build());
    }
}
