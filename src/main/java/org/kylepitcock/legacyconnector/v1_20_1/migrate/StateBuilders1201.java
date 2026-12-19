package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Map;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * {@code StateDefinition.Builder.add(properties...)} of a translated mod. A vanilla super class that gained a property after the mod's version adds it
 * itself now ({@code LeavesBlock} got {@code waterlogged} in 1.19), and the mod's own {@code createBlockStateDefinition} adding the same property again
 * threw "duplicate property": Twilight Forest's mangrove leaves fell back to a plain stand-in block. A property the builder already holds as the very same
 * object is skipped (the block has it, as the mod wanted); a different property under a taken name still throws, as it did.
 */
public final class StateBuilders1201 {
    private static volatile java.lang.reflect.Field propertiesField;

    private StateBuilders1201() {}

    public static StateDefinition.Builder<?, ?> add(StateDefinition.Builder<?, ?> builder, Property<?>[] properties) {
        Map<String, Property<?>> held = held(builder);
        for (Property<?> p : properties) {
            if (held != null && p != null && held.get(p.getName()) == p) continue;
            builder.add(p);
        }
        return builder;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Property<?>> held(StateDefinition.Builder<?, ?> builder) {
        try {
            java.lang.reflect.Field f = propertiesField;
            if (f == null) {
                f = StateDefinition.Builder.class.getDeclaredField("properties");
                org.kylepitcock.legacyconnector.compat.jdk.ReflectionCompat.setAccessible(f, true);
                propertiesField = f;
            }
            return (Map<String, Property<?>>) f.get(builder);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null; // unreadable: add as the mod did
        }
    }
}
