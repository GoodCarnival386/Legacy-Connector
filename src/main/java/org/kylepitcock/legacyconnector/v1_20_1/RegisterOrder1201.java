package org.kylepitcock.legacyconnector.v1_20_1;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Forge 1.20.1's place of the mob effect {@code RegisterEvent} for translated mods' handlers. Forge fired the block registry before mob effects; NeoForge
 * 1.21.1 fires mob effects first. A 1.20.1 library that queues all its content when the block event comes and refuses registries whose event has passed
 * (Cyclops Core's effect configs: "Tried registering ... after its registration event") then fails. The mob effect event of every translated handler is
 * held back and delivered once all handlers have had the block event (when the next register event comes), as Forge did: one handler may queue content
 * at the block event that another one registers at the mob effect event. Only mob effects move: other registries NeoForge fires earlier (fluids, sound
 * events, attributes) keep NeoForge's place, since translated code already relies on some of them being there at block construction (fluid blocks take
 * their fluid, not a supplier). The registries stay open until every event has been posted, so the replayed event registers normally. Native mods and
 * {@code DeferredRegister}s keep NeoForge's order.
 */
public final class RegisterOrder1201 {
    private RegisterOrder1201() {}

    /** Registries NeoForge fires before blocks that translated handlers get after the block event, as on Forge 1.20.1. */
    static final List<ResourceKey<? extends Registry<?>>> AFTER_BLOCKS_IN_FORGE = List.of(Registries.MOB_EFFECT);

    private record Held(Consumer<Event> listener, ResourceKey<? extends Registry<?>> key) {}

    private static final Object LOCK = new Object();
    private static final List<Held> HELD = new ArrayList<>();
    private static boolean blocksSeen, released;

    /** Wraps a translated mod's listener (already wrapped by the load guard, so a failure is put on its own mod); other events pass straight through. */
    @SuppressWarnings("unchecked")
    public static <T extends Event> Consumer<T> ordered(Consumer<T> listener) {
        Consumer<Event> self = (Consumer<Event>) listener;
        return event -> {
            if (!(event instanceof RegisterEvent re)) {
                listener.accept(event);
                return;
            }
            ResourceKey<? extends Registry<?>> key = re.getRegistryKey();
            List<Held> release = null;
            synchronized (LOCK) {
                if (!blocksSeen && AFTER_BLOCKS_IN_FORGE.contains(key)) {
                    HELD.add(new Held(self, key));
                    return;
                }
                if (key.equals(Registries.BLOCK)) {
                    blocksSeen = true;
                } else if (blocksSeen && !released) {
                    released = true;
                    release = new ArrayList<>(HELD);
                    HELD.clear();
                }
            }
            if (release != null) release(release);
            listener.accept(event);
        };
    }

    /** Delivers the held events: registry by registry in Forge's order, each to the listeners in the order they had it. */
    private static void release(List<Held> held) {
        held.sort(Comparator.comparingInt(h -> AFTER_BLOCKS_IN_FORGE.indexOf(h.key())));
        Map<ResourceKey<? extends Registry<?>>, RegisterEvent> events = new HashMap<>();
        for (Held h : held) {
            RegisterEvent e = events.computeIfAbsent(h.key(), RegisterOrder1201::newEvent);
            if (e != null) h.listener().accept(e);
        }
    }

    /** Test hook: forgets the state of the register phase. */
    static void reset() {
        synchronized (LOCK) {
            HELD.clear();
            blocksSeen = false;
            released = false;
        }
    }

    private static volatile Constructor<RegisterEvent> ctor;

    static RegisterEvent newEvent(ResourceKey<? extends Registry<?>> key) {
        try {
            Registry<?> registry = BuiltInRegistries.REGISTRY.get(key.location());
            if (registry == null) return null;
            Constructor<RegisterEvent> c = ctor;
            if (c == null) {
                c = RegisterEvent.class.getDeclaredConstructor(ResourceKey.class, Registry.class);
                c.setAccessible(true);
                ctor = c;
            }
            return c.newInstance(key, registry);
        } catch (ReflectiveOperationException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Forge1201").warn("Cannot replay the register event of {}: {}", key.location(), e.toString());
            return null;
        }
    }
}
