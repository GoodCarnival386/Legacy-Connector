package org.kylepitcock.legacyconnector.v1_6_4.bridge;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_6_4.net.minecraft.src.RenderPlayerAPI;
import legacyconnector.v1_6_4.net.minecraft.src.RenderPlayerBase;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import org.kylepitcock.legacyconnector.v1_7_10.client.RenderContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs {@code renderSpecials} of the 1.3 to 1.4.7 player renderer hook API ({@link RenderPlayerAPI}) from the layer that posts 1.7.10's
 * {@code RenderPlayerEvent.Specials}: after the game drew the player, in the model's matrix, where {@code RenderPlayer.renderSpecials} ran. The other callbacks of
 * the API replaced how the player itself is drawn or posed, which the modern renderer does; they are not run. Client only, render thread.
 */
public final class RenderPlayerHooks {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    private static final Map<String, Class<?>> TYPES = new LinkedHashMap<>();
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();
    private static volatile int size;

    private RenderPlayerHooks() {}

    public static void register(String id, Class<?> type) {
        if (id == null) throw new NullPointerException("Argument 'id' can not be null");
        if (type == null) throw new NullPointerException("Argument 'baseClass' can not be null");
        if (!RenderPlayerBase.class.isAssignableFrom(type)) throw new IllegalArgumentException(type.getName() + " is no RenderPlayerBase");
        synchronized (TYPES) {
            Class<?> before = TYPES.putIfAbsent(id, type);
            if (before == type) return;
            if (before != null) {
                LOG.warn("Player renderer hook API: the id {} is taken by {}; {} is not registered", id, before.getName(), type.getName());
                return;
            }
            size = TYPES.size();
        }
        LOG.info("Player renderer hook API: {} ({}) draws its renderSpecials on the players; callbacks that replace the player's own drawing or pose are not run", id, type.getSimpleName());
    }

    /** Whether an add-on is registered (the specials layer does its work then). */
    public static boolean active() {
        return size > 0;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, RenderPlayerBase> bases(RenderPlayer renderer) {
        Object[] held = (Object[]) renderer.mcc$hookBases;
        if (held != null && (Integer) held[0] == size) return (Map<String, RenderPlayerBase>) held[1];
        Map<String, RenderPlayerBase> bases = held == null ? new LinkedHashMap<>() : (Map<String, RenderPlayerBase>) held[1];
        Map<String, Class<?>> types;
        synchronized (TYPES) {
            types = new LinkedHashMap<>(TYPES);
        }
        renderer.mcc$hookBases = new Object[] {types.size(), bases}; // first: a constructor may ask for getRenderPlayerBase
        RenderPlayerAPI api = new RenderPlayerAPI(renderer);
        for (var e : types.entrySet()) {
            if (bases.containsKey(e.getKey())) continue;
            try {
                Constructor<?> c;
                boolean named = true;
                try {
                    c = e.getValue().getDeclaredConstructor(RenderPlayerAPI.class, String.class);
                } catch (NoSuchMethodException none) {
                    c = e.getValue().getDeclaredConstructor(RenderPlayerAPI.class);
                    named = false;
                }
                c.setAccessible(true);
                bases.put(e.getKey(), (RenderPlayerBase) (named ? c.newInstance(api, e.getKey()) : c.newInstance(api)));
            } catch (InvocationTargetException ex) {
                report(e.getValue(), "constructor", ex.getCause());
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
                report(e.getValue(), "constructor", ex);
            }
        }
        return bases;
    }

    /** {@code getRenderPlayerBase(id)}: the add-on's object for this renderer, or null. */
    public static RenderPlayerBase base(RenderPlayer renderer, String id) {
        return size == 0 ? null : bases(renderer).get(id);
    }

    /** Runs the registered {@code renderSpecials} callbacks in the API's order, each in a matrix of its own. */
    public static void renderSpecials(RenderPlayer renderer, EntityPlayer player, float partialTicks) {
        List<RenderPlayerBase> all = new ArrayList<>(bases(renderer).values());
        for (int i = all.size() - 1; i >= 0; i--) {
            RenderPlayerBase base = all.get(i);
            draw(base, "beforeRenderSpecials", () -> base.beforeRenderSpecials(player, partialTicks));
        }
        if (!all.isEmpty()) {
            RenderPlayerBase last = all.get(all.size() - 1);
            draw(last, "renderSpecials", () -> last.renderSpecials(player, partialTicks)); // one without an override passes on to the one before it
        }
        for (RenderPlayerBase base : all) draw(base, "afterRenderSpecials", () -> base.afterRenderSpecials(player, partialTicks));
    }

    /** The {@code super.renderSpecials(...)} of an add-on. */
    public static void next(RenderPlayerBase base, EntityPlayer player, float partialTicks) {
        RenderPlayer renderer = org.kylepitcock.legacyconnector.v1_7_10.bridge.EventBridge1710.playerRenderer();
        RenderPlayerBase before = null;
        for (RenderPlayerBase b : bases(renderer).values()) {
            if (b == base) break;
            before = b;
        }
        if (before == null) return;
        RenderPlayerBase target = before;
        draw(target, "renderSpecials", () -> target.renderSpecials(player, partialTicks));
    }

    private static void draw(RenderPlayerBase base, String hook, Runnable callback) {
        RenderContext.push();
        try {
            callback.run();
        } catch (RuntimeException | LinkageError e) {
            report(base.getClass(), hook, e);
        } finally {
            RenderContext.pop();
        }
    }

    private static void report(Class<?> type, String hook, Throwable error) {
        if (REPORTED.add(type.getName() + "#" + hook)) LOG.error("Player renderer hook API: {} of {} failed; the player is drawn without it (logged once)", hook, type.getName(), error);
    }
}
