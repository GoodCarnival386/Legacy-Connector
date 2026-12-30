package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.world.level.block.entity.BannerPattern;

/**
 * Banner patterns and paintings were built-in registries up to 1.20.4: one object per entry, the same in every world and before the first one. Mods keep
 * tables over those objects and compare them with {@code ==} (an {@code IdentityHashMap} from pattern to texture). 1.21.1 reads them from data packs, so
 * each world, and each side of it, had equal objects of its own and such a table answered null. Both are records: equal ones of the same name are made one
 * object here. Two names for the same content stay two objects, as a registry refuses one object under two names.
 */
public final class OneObjectPerEntry1201 {
    private record Entry(ResourceLocation name, Object value) {}

    private static final Map<Entry, Object> OBJECTS = new ConcurrentHashMap<>();

    private OneObjectPerEntry1201() {}

    /** The object every world uses for the entry {@code name} of a registry; anything but a banner pattern or a painting is returned as it is. */
    @SuppressWarnings("unchecked")
    public static <T> T of(ResourceLocation name, T value) {
        if (!(value instanceof BannerPattern) && !(value instanceof PaintingVariant)) return value;
        Entry entry = new Entry(name, value);
        Object known = OBJECTS.get(entry);
        if (known != null) return (T) known;
        // under a name of its own the object may be the one of the entry named like the texture
        Object own = name.equals(asset(value)) ? value : copy(value);
        known = OBJECTS.putIfAbsent(entry, own);
        return (T) (known == null ? own : known);
    }

    /** The object of the entry named like its texture, which the entries of the game and of 1.20.1 mods are. */
    public static <T> T of(T value) {
        ResourceLocation name = asset(value);
        return name == null ? value : of(name, value);
    }

    private static ResourceLocation asset(Object value) {
        return value instanceof BannerPattern pattern ? pattern.assetId() : value instanceof PaintingVariant painting ? painting.assetId() : null;
    }

    private static Object copy(Object value) {
        return value instanceof BannerPattern p ? new BannerPattern(p.assetId(), p.translationKey())
                : value instanceof PaintingVariant v ? new PaintingVariant(v.width(), v.height(), v.assetId()) : value;
    }
}
