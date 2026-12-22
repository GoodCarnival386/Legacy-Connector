package org.kylepitcock.legacyconnector.v1_14_4.migrate;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.IRenderFactory1165;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.RenderingRegistry1165;

/**
 * Forge 28's {@code RenderingRegistry.registerEntityRenderingHandler(Class, IRenderFactory)}: 1.14 kept entity renderers by entity class and asked the
 * superclasses for a class without one; 1.15 keeps them by entity type, and a type does not know its class before an entity exists. The factory is
 * bound to the type of the first entity of the class (or a subclass) that enters the client's level, before it is drawn.
 */
public final class ClassRenderers1144 {
    private ClassRenderers1144() {}

    private static final Map<Class<?>, IRenderFactory1165<?>> BY_CLASS = new ConcurrentHashMap<>();
    private static final Set<EntityType<?>> SEEN = ConcurrentHashMap.newKeySet();
    private static boolean listening;

    public static synchronized void register(Class<?> entityClass, IRenderFactory1165<?> factory) {
        BY_CLASS.put(entityClass, factory);
        SEEN.clear();
        if (listening) return;
        listening = true;
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, true, EntityJoinLevelEvent.class, ClassRenderers1144::joined);
    }

    private static final Map<Class<?>, EntityType<?>> TYPES = new ConcurrentHashMap<>();

    /** The type of the entities of exactly that class: the game's own by the declarations in {@code EntityType}, a mod's once one was in the client's level; or null. */
    static EntityType<?> typeOf(Class<?> entityClass) {
        if (!TYPES.containsKey(entityClass)) declared();
        return TYPES.get(entityClass);
    }

    /** {@code public static final EntityType<Pig> PIG}: the class is in the field's generic signature. */
    private static synchronized void declared() {
        if (TYPES.containsKey(net.minecraft.world.entity.animal.Pig.class)) return;
        for (java.lang.reflect.Field f : EntityType.class.getFields()) {
            if (f.getType() != EntityType.class || !(f.getGenericType() instanceof java.lang.reflect.ParameterizedType t)
                    || !(t.getActualTypeArguments()[0] instanceof Class<?> c)) continue;
            try {
                TYPES.putIfAbsent(c, (EntityType<?>) f.get(null));
            } catch (IllegalAccessException e) {
                // public fields only
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void joined(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();
        if (!SEEN.add(entity.getType())) return;
        TYPES.put(entity.getClass(), entity.getType());
        IRenderFactory1165<?> factory = find(BY_CLASS, entity.getClass());
        if (factory != null) RenderingRegistry1165.registerEntityRenderingHandler((EntityType) entity.getType(), (IRenderFactory1165) factory);
    }

    /**
     * The value of the class or of its nearest superclass that has one. A game class counts only for its own entities: a mod's zombie subclass of another
     * mod has its own type and renderer, which 1.14 found first.
     */
    static <V> V find(Map<Class<?>, V> byClass, Class<?> entityClass) {
        for (Class<?> c = entityClass; c != null && c != Object.class; c = c.getSuperclass()) {
            V found = byClass.get(c);
            if (found != null && (c == entityClass || !c.getName().startsWith("net.minecraft."))) return found;
        }
        return null;
    }
}
