package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.kylepitcock.legacyconnector.core.LegacyModRecord;
import org.kylepitcock.legacyconnector.core.LegacyMods;
import org.kylepitcock.legacyconnector.core.swap.ClassSwaps;
import org.kylepitcock.legacyconnector.core.swap.PlayerSwapRuntime;
import org.kylepitcock.legacyconnector.core.swap.SwapAdapter;
import org.kylepitcock.legacyconnector.core.swap.SwapSlot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 1.12.2's side of the class swap ({@link ClassSwaps}): a coremod that made {@code PlayerList} construct a mod subclass of {@code EntityPlayerMP} (and
 * {@code PlayerControllerMP} one of {@code EntityPlayerSP}, {@code NetHandlerPlayClient} one of {@code EntityOtherPlayerMP}) gets its class as the legacy
 * view of the matching modern player; the methods that class overrides are run from the modern player by the {@code PlayerSwap*Mixin}s.
 */
public final class PlayerSwaps1122 implements SwapAdapter {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    private static final String MC = "1.12.2";
    private static final String SHIM = "legacyconnector.v1_12_2.";
    private static final PlayerSwaps1122 INSTANCE = new PlayerSwaps1122();
    private static final java.util.concurrent.ConcurrentHashMap<String, Class<?>> CLASSES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Class<?> MISSING = Void.class;

    private PlayerSwaps1122() {}

    /** Called when the 1.12.2 bridges start: forwards a swapped class's overrides, reports the swaps once the server starts. */
    public static void register(net.neoforged.bus.api.IEventBus gameBus) {
        if (!ClassSwaps.ACTIVE) return;
        PlayerSwapRuntime.register(INSTANCE);
        gameBus.addListener((net.neoforged.neoforge.event.server.ServerStartingEvent e) -> report());
    }

    private static String vanillaClass(Player player) {
        if (player instanceof ServerPlayer) return "net/minecraft/entity/player/EntityPlayerMP";
        if (!player.level().isClientSide()) return null;
        for (Class<?> c = player.getClass(); c != null; c = c.getSuperclass()) {
            String n = c.getName();
            if (n.equals("net.minecraft.client.player.LocalPlayer")) return "net/minecraft/client/entity/EntityPlayerSP";
            if (n.equals("net.minecraft.client.player.RemotePlayer")) return "net/minecraft/client/entity/EntityOtherPlayerMP";
        }
        return null;
    }

    /** The mod class by its dotted name, from whichever mod's loader has it (null when it is not in this pack). */
    private static Class<?> modClass(String internal) {
        Class<?> found = CLASSES.computeIfAbsent(internal, name -> {
            String dotted = name.replace('/', '.');
            for (LegacyModRecord rec : LegacyMods.all()) {
                if (rec.mainClass == null) continue;
                try {
                    return Class.forName(dotted, true, rec.mainClass.getClassLoader());
                } catch (ClassNotFoundException | LinkageError e) {
                    // another mod's loader
                }
            }
            return MISSING;
        });
        return found == MISSING ? null : found;
    }

    /**
     * The legacy view of a modern player as the swapped mod class, built with the mod's own constructor while the shim's base constructor adopts the modern
     * player (the view binding of {@code EntityBridge1122}); null when no swap applies to this kind of player or the class cannot be built (the plain shim
     * view is used and the reason logged).
     */
    public static Entity view(Player modern) {
        if (!ClassSwaps.ACTIVE) return null;
        String vanilla = vanillaClass(modern);
        ClassSwaps.Swap swap = vanilla == null ? null : ClassSwaps.find(MC, vanilla);
        if (swap == null) return null;
        Class<?> cls = modClass(swap.mod());
        if (cls == null) return null;
        try {
            Constructor<?> ctor = constructor(cls, swap.ctorDesc());
            Object[] args = arguments(ctor.getParameterTypes(), modern);
            ctor.setAccessible(true);
            Entity view = (Entity) EntityBridge1122.construct(modern, () -> ctor.newInstance(args));
            if (view.mcc$entity != modern) view.mcc$entity = modern;
            return view;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warn("The coremod's player class {} could not be made for {}; the plain legacy player is used: {}", cls.getName(), modern.getName().getString(), e.toString());
            return null;
        }
    }

    private static Constructor<?> constructor(Class<?> cls, String desc) throws NoSuchMethodException {
        List<String> wanted = new ArrayList<>();
        for (int i = 1; desc.charAt(i) != ')';) {
            int start = i;
            while (desc.charAt(i) == '[') i++;
            if (desc.charAt(i) == 'L') i = desc.indexOf(';', i);
            i++;
            String one = desc.substring(start, i);
            wanted.add(one.startsWith("L") ? SHIM + one.substring(1, one.length() - 1).replace('/', '.') : one);
        }
        for (Constructor<?> c : cls.getDeclaredConstructors()) {
            Class<?>[] types = c.getParameterTypes();
            if (types.length != wanted.size()) continue;
            boolean same = true;
            for (int i = 0; i < types.length && same; i++) {
                String w = wanted.get(i);
                same = w.length() <= 2 ? types[i].isPrimitive() : types[i].getName().equals(w);
            }
            if (same) return c;
        }
        throw new NoSuchMethodException(cls.getName() + desc);
    }

    /** The values for the constructor the game called: the server, the world, the profile, the client; the rest (managers, connections, statistics) are not the view's business. */
    private static Object[] arguments(Class<?>[] types, Player modern) {
        Object[] out = new Object[types.length];
        for (int i = 0; i < types.length; i++) {
            Class<?> t = types[i];
            if (t.isAssignableFrom(legacyconnector.v1_12_2.net.minecraft.world.World.class) || legacyconnector.v1_12_2.net.minecraft.world.World.class.isAssignableFrom(t)) {
                var world = WorldBridge1122.wrap(modern.level());
                out[i] = t.isInstance(world) ? world : null;
            } else if (t == legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer.class) {
                out[i] = legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer.mcc$instance();
            } else if (t == com.mojang.authlib.GameProfile.class) {
                out[i] = modern.getGameProfile();
            } else if (t.getName().equals(SHIM + "net.minecraft.client.Minecraft")) {
                out[i] = legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft();
            } else if (t.isPrimitive()) {
                out[i] = t == boolean.class ? (Object) false : t == long.class ? (Object) 0L : t == double.class ? (Object) 0.0 : t == float.class ? (Object) 0.0f : (Object) 0;
            }
        }
        return out;
    }

    @Override
    public Class<?> swappedClass(Player player) {
        Entity view = EntityBridge1122.wrap(player);
        if (view == null) return null;
        Class<?> cls = view.getClass();
        return cls.getName().startsWith(SHIM) || cls.getName().startsWith("org.kylepitcock.") ? null : cls;
    }

    private static final ClassValue<Set<String>> OVERRIDDEN = new ClassValue<>() {
        @Override
        protected Set<String> computeValue(Class<?> type) {
            Set<String> names = new LinkedHashSet<>();
            for (Class<?> c = type; c != null && !c.getName().startsWith(SHIM) && !c.getName().startsWith("java."); c = c.getSuperclass()) {
                for (Method m : c.getDeclaredMethods()) {
                    if (!java.lang.reflect.Modifier.isStatic(m.getModifiers()) && !m.isSynthetic()) names.add(m.getName() + "/" + m.getParameterCount());
                }
            }
            return names;
        }
    };

    private static int arity(SwapSlot slot) {
        return switch (slot) {
            case MOVE -> 4;
            case WAKE -> 3;
            case HURT -> 2;
            case KNOCKBACK -> 4;
            default -> 0;
        };
    }

    @Override
    public boolean overrides(Class<?> swapped, SwapSlot slot) {
        return OVERRIDDEN.get(swapped).contains(slot.legacy + "/" + arity(slot));
    }

    @Override
    public Object invoke(Player player, SwapSlot slot, Object a, Object b, Object c) {
        Entity view = EntityBridge1122.wrap(player);
        switch (slot) {
            case TICK -> view.onUpdate();
            case LIVING_UPDATE -> ((legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase) view).onLivingUpdate();
            case RIDE -> view.updateRidden();
            case DISMOUNT -> view.dismountRidingEntity();
            case MOVE -> {
                var pos = (net.minecraft.world.phys.Vec3) b;
                view.move(legacyconnector.v1_12_2.net.minecraft.entity.MoverType.valueOf(((net.minecraft.world.entity.MoverType) a).name()), pos.x, pos.y, pos.z);
            }
            case WAKE -> ((legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer) view).wakeUpPlayer((Boolean) a, (Boolean) b, !(Boolean) a);
            case HURT -> {
                return view.attackEntityFrom(legacyconnector.v1_12_2.net.minecraft.util.DamageSource.mcc$of((net.minecraft.world.damagesource.DamageSource) a), (Float) b);
            }
            case KNOCKBACK -> ((legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase) view).knockBack(null, (float) (double) (Double) a, (Double) b, (Double) c);
            case SPECTATOR -> {
                return ((legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer) view).isSpectator();
            }
            case SNEAKING -> {
                return view.isSneaking();
            }
            case IN_WALL -> {
                return view.isEntityInsideOpaqueBlock();
            }
            default -> {
                return PlayerSwapRuntime.NOT_HANDLED;
            }
        }
        return PlayerSwapRuntime.VOID;
    }

    /** One start-up line per swap: which overrides are forwarded and which have no place (the full report lists them at info level). */
    private static void report() {
        for (ClassSwaps.Swap swap : ClassSwaps.all()) {
            if (!swap.mc().equals(MC) || !swap.kind().equals("new")) continue;
            Class<?> cls = modClass(swap.mod());
            if (cls == null) {
                LOG.info("Legacy coremod class swap: {} is not loaded in this pack ({} stays the game's own class)", swap.mod(), swap.vanilla());
                continue;
            }
            List<String> forwarded = new ArrayList<>();
            List<String> noPlace = new ArrayList<>();
            Set<String> declared = OVERRIDDEN.get(cls);
            Set<String> slotNames = new LinkedHashSet<>();
            for (SwapSlot slot : SwapSlot.values()) slotNames.add(slot.legacy + "/" + arity(slot));
            for (String d : declared) {
                String name = d.substring(0, d.indexOf('/'));
                if (slotNames.contains(d)) forwarded.add(name);
                else if (overridesShim(cls, name, Integer.parseInt(d.substring(d.indexOf('/') + 1)))) noPlace.add(name);
            }
            LOG.info("Legacy coremod class swap: the game's {} is a {} for the legacy mod; {} override(s) are forwarded from the modern player {}, {} have no place yet {}",
                    swap.vanilla().substring(swap.vanilla().lastIndexOf('/') + 1), cls.getSimpleName(), forwarded.size(), forwarded, noPlace.size(), noPlace);
        }
    }

    /** Whether a shim superclass declares the method (an override of the game's, not a method of the mod). */
    private static boolean overridesShim(Class<?> cls, String name, int arity) {
        for (Class<?> c = cls.getSuperclass(); c != null; c = c.getSuperclass()) {
            if (!c.getName().startsWith(SHIM)) continue;
            for (Method m : c.getDeclaredMethods()) if (m.getName().equals(name) && m.getParameterCount() == arity) return true;
        }
        return false;
    }
}
