package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import org.kylebeep.legacyconnector.v1_12_2.entity.MenuView1122;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites.Site;

/**
 * Methods of 1.12.2 that every class of a family has (a container's {@code canInteractWith}, a renderer's {@code getEntityTexture}, a screen's
 * {@code initGui}), hooked at their start and their end: the places are made from the loader's list, one {@link Method} per class it names, and each is asked
 * where the modern game asks its own class of that family. A game without such a hook tests one constant at each of them.
 */
public final class CoremodAsked1122 {
    private static final String SHIM = "legacyconnector.v1_12_2.";
    private static final String MC = "net/minecraft/";

    private CoremodAsked1122() {}

    /** The hooks at the start and the end of one method; {@code methods} are its keys up to the {@code #} (a class can have a bridge method beside it). */
    public static final class Method {
        private final Site start, changed, done;

        /** {@code result}: what the method answers, null for nothing ({@code Object}: any object). {@code offered}: the object the method is called on, then its arguments. */
        Method(String label, Collection<String> methods, Class<?> value, Class<?> result, Class<?>... offered) {
            this.start = CoremodSites.site(label + " (start)", offered, keys(methods, "#head", "#after:aload 0", "#after:aload 1")).returns(void.class);
            this.done = CoremodSites.site(label + " (end)", offered, keys(methods, "#tail")).returns(void.class);
            if (result == null) {
                this.changed = null;
                return;
            }
            Class<?>[] all = new Class<?>[offered.length + 1];
            all[0] = value;
            System.arraycopy(offered, 0, all, 1, offered.length);
            this.changed = CoremodSites.site(label + " (answer)", all, keys(methods, "#tail")).returns(result);
        }

        private static String[] keys(Collection<String> methods, String... places) {
            return CoremodSites.withSwapped(methods.stream().flatMap(m -> java.util.Arrays.stream(places).map(p -> m + p)).toArray(String[]::new));
        }

        /** {@link Site#besideShim} for all of it. */
        Method besideShim() {
            start.besideShim();
            done.besideShim();
            if (changed != null) changed.besideShim();
            return this;
        }

        public boolean listed() {
            return start.listed() || done.listed() || changed != null && changed.listed();
        }

        public void start(Object... values) {
            if (start.listed() && start.active()) start.fire(values);
        }

        public void end(Object... values) {
            if (done.listed() && done.active()) done.fire(values);
        }

        /** The whole call where only its answer is known: the hooks at the start, the answer the hooks at the end make of {@code own}, then the ones that only look. */
        public Object answer(Object own, Object... values) {
            start(values);
            Object answer = own;
            if (changed != null && changed.listed() && changed.active()) {
                Object[] all = new Object[values.length + 1];
                all[0] = own;
                System.arraycopy(values, 0, all, 1, values.length);
                answer = changed.modify(0, all);
            }
            end(values);
            return answer;
        }
    }

    /** One {@link Method} for each class under {@code prefix} the list names with a method that starts with {@code method}. */
    static Map<String, Method> family(String label, String prefix, String method, Class<?> value, Class<?> result, Class<?>... offered) {
        Map<String, Method> out = new HashMap<>();
        byClass(CoremodSites.listedKeys(), prefix, method).forEach((c, methods) ->
                out.put(c, new Method(label + " of " + c.substring(c.lastIndexOf('/') + 1), methods, value, result, offered)));
        return Map.copyOf(out);
    }

    /** Class to its keys up to the {@code #}, of the listed keys whose class starts with {@code prefix} and whose method starts with {@code method}. */
    static Map<String, Set<String>> byClass(Collection<String> listed, String prefix, String method) {
        Map<String, Set<String>> out = new TreeMap<>();
        for (String key : listed) {
            String k = key.startsWith(CoremodSites.SWAPPED) ? key.substring(CoremodSites.SWAPPED.length()) : key;
            int hash = k.indexOf('#');
            int dot = k.indexOf('.');
            if (hash < 0 || dot < 0 || dot > hash || !k.startsWith(prefix) || !k.startsWith(method, dot + 1)) continue;
            out.computeIfAbsent(k.substring(0, dot), c -> new TreeSet<>()).add(k.substring(0, hash));
        }
        return out;
    }

    /** The name ({@code net/minecraft/...}) of the nearest class of the game's own above {@code type}, itself included, or null. */
    static String gameClass(Class<?> type) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) if (c.getName().startsWith(SHIM)) return c.getName().substring(SHIM.length()).replace('.', '/');
        return null;
    }

    /**
     * {@link #gameClass}, or null when a mod's class in between has this method itself: 1.12.2 then ran that one. The layer's own views of the modern game's
     * objects stand for the game's class they extend, whatever they declare.
     */
    static String runs(Class<?> type, String method) {
        for (Class<?> c = type; c != null && !c.getName().startsWith(SHIM); c = c.getSuperclass()) {
            if (c.getName().startsWith("org.kylebeep.legacyconnector.")) continue;
            try {
                for (var m : c.getDeclaredMethods()) if (m.getName().equals(method)) return null;
            } catch (LinkageError e) {
                return null; // a class of an absent mod in a signature: which method runs is not known
            }
        }
        return gameClass(type);
    }

    // ---- world: Biome.getTemperature(pos)

    private static final Class<?> BIOME = legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.class;
    private static final Class<?> BLOCK_POS = legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.class;

    /** Biome.getTemperature(pos), which rain, snow and ice ask. Values: the biome, the position. */
    public static final Method TEMPERATURE = new Method("biome temperature", Set.of(MC + "world/biome/Biome.func_180626_a(Lnet/minecraft/util/math/BlockPos;)F"),
            float.class, float.class, BIOME, BLOCK_POS);
    private static final Map<Biome, ResourceLocation> BIOME_KEYS = Collections.synchronizedMap(new WeakHashMap<>());

    /** {@link #TEMPERATURE} for a biome of a running world. */
    public static float temperature(Biome biome, BlockPos pos, float own) {
        ResourceLocation key = biomeKey(biome);
        if (key == null) return own;
        return TEMPERATURE.answer(own, BiomeBridge1122.legacy(key), legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.mcc$of(pos.immutable())) instanceof Float f
                && Float.isFinite(f) ? f : own;
    }

    /** The name of a biome of a running world, or null. */
    static ResourceLocation biomeKey(Biome biome) {
        ResourceLocation key = BIOME_KEYS.get(biome);
        if (key == null) {
            var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
            key = server == null ? null : server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getKey(biome);
            if (key == null && net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) key = Client.biomeKey(biome);
            if (key != null) BIOME_KEYS.put(biome, key);
        }
        return key;
    }

    // ---- containers: canInteractWith(player)

    private static final Map<String, Method> CONTAINERS = family("container in reach", MC + "inventory/", "func_75145_c(", boolean.class, boolean.class,
            legacyconnector.v1_12_2.net.minecraft.inventory.Container.class, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer.class);
    private static final boolean ANY_CONTAINER = !CONTAINERS.isEmpty();
    private static final ClassValue<Method> CONTAINER = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            String c = runs(type, "canInteractWith");
            return c == null ? null : CONTAINERS.get(c);
        }
    };

    /** Container.canInteractWith of the player's open container, where the modern game asks its menu: the hooks' answer, or {@code own}. */
    public static boolean mayInteract(Player player, boolean own) {
        if (!ANY_CONTAINER) return own;
        var container = MenuView1122.of(player.containerMenu);
        Method hooked = container == null ? null : CONTAINER.get(container.getClass());
        if (hooked == null) return own;
        Object legacy = EntityBridge1122.wrap(player);
        return legacy == null ? own : hooked.answer(own, container, legacy) instanceof Boolean b ? b : own;
    }

    // ---- network: NetHandlerPlayServer.processChatMessage

    /** NetHandlerPlayServer.processChatMessage, which had chat and commands ({@code /...}). Values: the connection, the packet. */
    public static final Method CHAT = new Method("chat message received", Set.of(MC + "network/NetHandlerPlayServer.func_147354_a(Lnet/minecraft/network/play/client/CPacketChatMessage;)V"),
            null, null, legacyconnector.v1_12_2.net.minecraft.network.NetHandlerPlayServer.class,
            legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketChatMessage.class);

    /**
     * {@link #CHAT}, at the start or the end of the packet's handling. The modern game checks the text on the network thread and hands the rest to the server's,
     * in order; the hooks go there too, before and after it.
     */
    public static void chat(ServerPlayer player, String text, boolean end) {
        player.server.execute(() -> {
            if (!(EntityBridge1122.wrap(player) instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP legacy)) return;
            Object connection = legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP.mcc$get$connection(legacy);
            var packet = new legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketChatMessage(text);
            if (end) CHAT.end(connection, packet);
            else CHAT.start(connection, packet);
        });
    }

    static void touch() {}

    /** The families only a client has. */
    public static final class Client {
        private Client() {}

        static void touch() {}

        static ResourceLocation biomeKey(Biome biome) {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            return level == null ? null : level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getKey(biome);
        }

        // ---- renderers: getEntityTexture(entity)

        private static final Map<String, Method> TEXTURES = family("entity texture", MC + "client/renderer/entity/", "func_110775_a(",
                legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation.class, Object.class,
                legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.Render.class, legacyconnector.v1_12_2.net.minecraft.entity.Entity.class);
        private static final boolean ANY_TEXTURE = !TEXTURES.isEmpty();
        private static final ClassValue<Method> TEXTURE = new ClassValue<>() {
            @Override
            protected Method computeValue(Class<?> type) {
                String c = runs(type, "getEntityTexture");
                return c == null ? null : TEXTURES.get(c);
            }
        };

        /** Render.getEntityTexture, where the modern game's renderer of a living entity asks for its texture: the hooks' answer, or {@code own}. */
        public static ResourceLocation texture(net.minecraft.world.entity.Entity entity, ResourceLocation own) {
            if (!ANY_TEXTURE || own == null) return own;
            Object legacy = EntityBridge1122.wrap(entity);
            if (!(legacy instanceof legacyconnector.v1_12_2.net.minecraft.entity.Entity view)) return own;
            var renderer = legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderManager.mcc$instance().getEntityClassRenderObject(view.getClass());
            Method hooked = renderer == null ? null : TEXTURE.get(renderer.getClass());
            if (hooked == null) return own;
            var before = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(own.getNamespace(), own.getPath());
            Object answer = hooked.answer(before, renderer, view);
            if (answer == before || !(answer instanceof legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation)) return own;
            ResourceLocation modern = ResourceLocation.tryParse(answer.toString());
            return modern == null ? own : modern;
        }

        // ---- screens: initGui()

        private static final Map<String, Method> SCREENS = family("screen set up", MC + "client/gui/", "func_73866_w_()", null, null,
                legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreen.class);

        /** Whether a coremod hooks initGui of any screen. */
        public static boolean anyScreen() {
            return !SCREENS.isEmpty();
        }

        /** The hooks in initGui of a screen of the game, by its 1.12.2 view, or null. */
        public static Method screen(Object view) {
            return SCREENS.isEmpty() || view == null ? null : screen(view.getClass(), SCREENS);
        }

        /** The nearest class of the game's own with a hook; the empty initGui of GuiScreen only runs for a screen without one of its own. */
        static Method screen(Class<?> type, Map<String, Method> screens) {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) {
                String name = c.getName().startsWith(SHIM) ? gameClass(c) : null;
                if (name == null || name.equals(MC + "client/gui/GuiScreen") && !name.equals(gameClass(type))) continue;
                Method found = screens.get(name);
                if (found != null) return found;
            }
            return null;
        }
    }
}
