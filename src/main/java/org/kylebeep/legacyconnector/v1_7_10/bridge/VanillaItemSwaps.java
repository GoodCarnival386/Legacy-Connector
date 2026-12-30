package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import org.kylebeep.legacyconnector.core.swap.ClassSwaps;
import org.objectweb.asm.Type;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The game's items that a coremod had made as a class of its mod ({@code Item.registerItems} with another {@code new}; the loader's {@code CoremodClassSwaps}
 * lists them). The legacy item is made as that class from the start, so {@code Items}, the registry and every stack give the mod's object, as in 1.7.10. It
 * still stands for the game's item; the kinds it lists beyond those the game has get modern items of their own ({@link ItemBridge#registerExtraKinds}).
 */
public final class VanillaItemSwaps {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Items");
    /** The items made so, with the registry name (no namespace) of the item each stands for. */
    private static final java.util.Map<Item, String> MADE = new ConcurrentHashMap<>();

    private VanillaItemSwaps() {}

    static java.util.Map<Item, String> made() {
        return MADE;
    }

    /** The mod's item for the game's {@code plain} one, or {@code plain} when no coremod swapped it (or the mod's class cannot be made). */
    static <T extends Item> T of(String fullName, Class<T> type, T plain) {
        String name = fullName.startsWith("minecraft:") ? fullName.substring(10) : null;
        ClassSwaps.Swap swap = name == null ? null : ClassSwaps.item("1.7.10", name);
        if (swap == null) return plain;
        try {
            Class<?> cls = load(swap.mod().replace('/', '.'));
            if (!type.isAssignableFrom(cls)) {
                LOG.warn("A coremod makes {} as {}, which is no {}: the plain item is used", fullName, cls.getName(), type.getName());
                return plain;
            }
            T item = type.cast(make(cls, swap.ctorDesc()));
            item.mcc$vanilla = plain.mcc$vanilla;
            // the setters the game called on the new item
            String key = plain.getUnlocalizedName();
            if (key != null && key.startsWith("item.")) item.setUnlocalizedName(key.substring(5));
            if (plain.getHasSubtypes()) item.setHasSubtypes(true);
            MADE.put(item, name);
            LOG.info("{} is {}, as the mod's coremod had it", fullName, cls.getName());
            return item;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warn("{} could not be made as {}: the plain item is used", fullName, swap.mod(), e);
            return plain;
        }
    }

    private static Class<?> load(String name) throws ClassNotFoundException {
        try {
            return Class.forName(name, true, Item.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            return Class.forName(name, true, Thread.currentThread().getContextClassLoader());
        }
    }

    private static Object make(Class<?> cls, String ctor) throws ReflectiveOperationException {
        String[] parts = ctor.split(" ");
        Type[] types = Type.getArgumentTypes(parts[0]);
        if (types.length != parts.length - 1) throw new NoSuchMethodException(cls.getName() + ctor);
        List<Class<?>> params = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        for (int i = 0; i < types.length; i++) {
            double n = Double.parseDouble(parts[i + 1]);
            switch (types[i].getSort()) {
                case Type.BOOLEAN -> { params.add(boolean.class); args.add(n != 0); }
                case Type.INT -> { params.add(int.class); args.add((int) n); }
                case Type.FLOAT -> { params.add(float.class); args.add((float) n); }
                case Type.LONG -> { params.add(long.class); args.add((long) n); }
                case Type.DOUBLE -> { params.add(double.class); args.add(n); }
                default -> throw new NoSuchMethodException(cls.getName() + ctor);
            }
        }
        var c = cls.getDeclaredConstructor(params.toArray(new Class<?>[0]));
        c.setAccessible(true);
        return c.newInstance(args.toArray());
    }
}
