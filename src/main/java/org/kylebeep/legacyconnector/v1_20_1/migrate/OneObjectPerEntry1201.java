package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.world.level.block.entity.BannerPattern;

/**
 * Banner patterns and paintings were built-in registries up to 1.20.4: one object per entry, the same in every world and before the first one. Mods keep
 * tables over those objects and compare them with {@code ==} (an {@code IdentityHashMap} from pattern to texture). 1.21.1 reads them from data packs, so
 * each world, and each side of it, had equal objects of its own and such a table answered null. Both are records: equal ones are made one object here.
 */
public final class OneObjectPerEntry1201 {
    private static final Map<Object, Object> OBJECTS = new ConcurrentHashMap<>();

    private OneObjectPerEntry1201() {}

    /** The object every world uses for {@code value}; anything but a banner pattern or a painting is returned as it is. */
    @SuppressWarnings("unchecked")
    public static <T> T of(T value) {
        if (!(value instanceof BannerPattern) && !(value instanceof PaintingVariant)) return value;
        Object known = OBJECTS.putIfAbsent(value, value);
        return known == null ? value : (T) known;
    }

    /** {@code codec}, reading each entry as its one object. */
    public static <T> Codec<T> reading(Codec<T> codec) {
        return codec.xmap(OneObjectPerEntry1201::of, Function.identity());
    }
}
