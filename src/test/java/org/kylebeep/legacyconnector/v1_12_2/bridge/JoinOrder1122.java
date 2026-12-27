package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;

/**
 * The program {@link JoinOrder1122Test} starts, in a game of its own because every other test lets items join. It writes the order in which the game's
 * blocks and items join the registries, and which calls let an item join. It also runs against the classes of an older build, which is how its reference was made.
 */
public final class JoinOrder1122 {
    private static final String GAME = "legacyconnector.v1_12_2.net.minecraft.";
    private static final String[] HOLDERS = {"creativetab.CreativeTabs", "item.Item$ToolMaterial", "item.ItemArmor$ArmorMaterial", "stats.StatList", "enchantment.EnumEnchantmentType",
            "potion.PotionType", "init.MobEffects", "init.PotionTypes", "init.Enchantments", "init.Biomes"};

    private JoinOrder1122() {}

    /** {@code walk}: a mod that walks the blocks and asks for the item of each; {@code calls}: which calls let an item join. */
    public static void main(String[] args) throws Exception {
        Field dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        Vanilla1122.ensureLoaded();
        for (String holder : new String[] {"Enchantments", "MobEffects"}) Class.forName(GAME + "init." + holder); // as the platform does before the first mod
        List<String> out = new ArrayList<>();
        if (args[0].equals("walk")) {
            out.add("blocks " + String.join(" ", numbered(Registries1122.BLOCKS)));
            out.add("items " + String.join(" ", numbered(Registries1122.ITEMS)));
            for (Block block : Block.REGISTRY) Item.getIdFromItem(Item.getItemFromBlock(block));
            out.add("items after a walk of the blocks " + String.join(" ", numbered(Registries1122.ITEMS)));
        } else {
            calls(out);
        }
        Files.write(Path.of(args[1]), out);
        Runtime.getRuntime().halt(0);
    }

    /** The names in the order a build from before the number tables numbered them. */
    private static List<String> numbered(Registries1122.Reg<?> registry) throws ReflectiveOperationException {
        try {
            Method forget = Registries1122.Reg.class.getDeclaredMethod("mcc$forgetEarlier"), earlier = Registries1122.Reg.class.getDeclaredMethod("mcc$earlier");
            forget.setAccessible(true);
            earlier.setAccessible(true);
            forget.invoke(registry);
            return new ArrayList<>(((Map<?, ?>) earlier.invoke(registry)).keySet().stream().map(String::valueOf).toList());
        } catch (NoSuchMethodException e) {
            return new ArrayList<>(((Map<?, ?>) field(Registries1122.Reg.class, "byName", registry)).keySet().stream().map(String::valueOf).toList());
        }
    }

    private static Object field(Class<?> c, String name, Object of) throws ReflectiveOperationException {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(of);
    }

    /** Every reading method of the game's own objects with the simplest arguments: the kind of object, the method, and what joined. */
    private static void calls(List<String> out) throws Exception {
        Map<?, ?> byName = (Map<?, ?>) field(Registries1122.Reg.class, "byName", Registries1122.ITEMS), byValue = (Map<?, ?>) field(Registries1122.Reg.class, "byValue", Registries1122.ITEMS);
        Map<?, ?> reverse = (Map<?, ?>) field(Vanilla1122.class, "ITEM_REVERSE", null);
        Set<?> unasked = new HashSet<>();
        Map<?, ?> onlyCounted = new TreeMap<>();
        try {
            unasked = (Set<?>) field(Registries1122.Reg.class, "unasked", Registries1122.ITEMS);
            onlyCounted = (Map<?, ?>) field(Registries1122.Reg.class, "onlyCounted", Registries1122.ITEMS);
        } catch (NoSuchFieldException e) {
            // an older build
        }
        List<Object> things = new ArrayList<>(((Map<?, ?>) field(Registries1122.Reg.class, "byName", Registries1122.BLOCKS)).values());
        things.addAll(byName.values());
        for (String holder : HOLDERS) {
            Class<?> c = Class.forName(GAME + holder);
            for (Field f : c.getFields()) {
                if (!Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                Object thing = f.get(null);
                if (thing != null && thing.getClass().getName().startsWith("legacyconnector.") && things.stream().noneMatch(t -> t == thing)) things.add(thing);
            }
        }
        Set<Object> start = new HashSet<>(byName.keySet());
        // its first use lets a hundred items join
        Class<?> ores = Class.forName("legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary", false, JoinOrder1122.class.getClassLoader());
        Field unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        boolean oresToCome = true;
        int before = numbered(Registries1122.ITEMS).size();
        Map<String, Set<String>> joined = new TreeMap<>();
        for (Object thing : things) {
            Method[] methods = thing.getClass().getMethods();
            Arrays.sort(methods, java.util.Comparator.comparing(Method::toString));
            for (Method m : methods) {
                String owner = m.getDeclaringClass().getName();
                if (!owner.startsWith("legacyconnector.") && !owner.contains(".legacyconnector.") || Modifier.isStatic(m.getModifiers()) || m.isBridge() || m.getParameterCount() > 4
                        || m.getName().matches("(set|register|mcc|add|clear|remove|put|func|init).*")) continue;
                Object[] args = Arrays.stream(m.getParameterTypes()).map(p -> argument(p, thing)).toArray();
                try {
                    m.setAccessible(true);
                    m.invoke(thing, args);
                } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                    // most of them want a world
                }
                if (oresToCome && !((sun.misc.Unsafe) unsafe.get(null)).shouldBeInitialized(ores)) {
                    oresToCome = false;
                    out.add("the ore dictionary is first used by " + kind(thing) + "." + m.getName() + "/" + args.length);
                    clear(start, byName, byValue, reverse, unasked);
                    onlyCounted.clear();
                    continue;
                }
                if (byName.size() == start.size() && onlyCounted.isEmpty()) continue;
                List<String> now = numbered(Registries1122.ITEMS);
                for (String name : now.subList(Math.min(before, now.size()), now.size())) {
                    joined.computeIfAbsent(kind(thing) + "." + m.getName() + "/" + args.length, k -> new TreeSet<>()).add(name.substring(name.indexOf(':') + 1));
                }
                clear(start, byName, byValue, reverse, unasked);
                onlyCounted.clear();
            }
        }
        joined.forEach((k, v) -> out.add(k + "\t" + (String.join(" ", v))));
    }

    /** The registry of items as it was before the call. */
    private static void clear(Set<Object> start, Map<?, ?> byName, Map<?, ?> byValue, Map<?, ?> reverse, Set<?> unasked) {
        for (Object name : new ArrayList<>(byName.keySet())) {
            if (start.contains(name)) continue;
            Object gone = byName.remove(name);
            byValue.remove(gone);
            unasked.remove(name);
            reverse.values().removeIf(v -> v == gone);
        }
    }

    private static String kind(Object thing) {
        if (thing instanceof Block) return "Block";
        if (thing instanceof Item) return "Item";
        Class<?> c = thing.getClass();
        while (c.getSuperclass() != null && c.getSuperclass().getName().startsWith(GAME) && !c.getSuperclass().getSimpleName().equals("Impl")) c = c.getSuperclass();
        return c.getSimpleName();
    }

    private static Object argument(Class<?> type, Object thing) {
        if (type == int.class) return 0;
        if (type == boolean.class) return false;
        if (type == float.class) return 0.0F;
        if (type == Random.class) return new Random(1);
        if (type == IBlockState.class) return thing instanceof Block b ? b.getDefaultState() : null;
        if (type == ItemStack.class) return thing instanceof Item i ? new ItemStack(i) : ItemStack.EMPTY;
        if (type == Item.class) return thing instanceof Item ? thing : null;
        if (type == NonNullList.class) return NonNullList.create();
        if (type == CreativeTabs.class) return CreativeTabs.SEARCH;
        return null;
    }
}
