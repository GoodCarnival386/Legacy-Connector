package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.mojang.datafixers.util.Either;
import java.lang.reflect.Field;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.FeaturePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.ListPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

/**
 * The text of a jigsaw element as 1.14 and 1.15 wrote it: {@code Single[minecraft:village/plains/houses/plains_temple_3]}, {@code List[first, second]},
 * {@code Feature[minecraft:block_pile]}. 1.16 split the single element in two and holds its template as one of two kinds
 * ({@code LegacySingle[Left[...]]}). Mods find an element of one of the game's pools by this text. An element class of a mod with a text of its own
 * keeps it.
 */
final class PoolElementText1152 {
    private PoolElementText1152() {}

    /** Whether a class takes its text from the game's element classes. */
    private static final ClassValue<Boolean> GAMES_TEXT = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return org.kylebeep.legacyconnector.util.Declared.publicOwner(type, "toString").getName().startsWith("net.minecraft.");
            } catch (NoSuchMethodException e) {
                return false;
            }
        }
    };

    static String text(Object element) {
        if (GAMES_TEXT.get(element.getClass())) {
            if (element instanceof SinglePoolElement && read(TEMPLATE, element) instanceof Either<?, ?> template
                    && template.left().orElse(null) instanceof ResourceLocation id) {
                return "Single[" + id + "]";
            }
            if (element instanceof ListPoolElement && read(ELEMENTS, element) instanceof List<?> elements) {
                return elements.stream().map(PoolElementNames1152::objectName).collect(Collectors.joining(", ", "List[", "]"));
            }
            if (element instanceof FeaturePoolElement feature && feature.feature.isBound() && feature.feature.value().feature().isBound()) {
                ResourceLocation id = BuiltInRegistries.FEATURE.getKey(feature.feature.value().feature().value().feature());
                if (id != null) return "Feature[" + id + "]";
            }
        }
        return element.toString();
    }

    private static final Field TEMPLATE = field(SinglePoolElement.class, "template");
    private static final Field ELEMENTS = field(ListPoolElement.class, "elements");

    private static Field field(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(owner.getSimpleName() + "." + name, e);
        }
    }

    private static Object read(Field field, Object element) {
        try {
            return field.get(element);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(field.toString(), e);
        }
    }
}
