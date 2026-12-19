package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.google.common.collect.Maps;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagManager;
import org.kylepitcock.legacyconnector.v1_17_1.migrate.Tag1171;

/**
 * 1.18.2's {@code net.minecraft.tags.Tag}: a class there (a list of values, {@code Tag.empty()}, {@code new Tag(collection)}), an interface in 1.17
 * ({@link Tag1171}, the stand-in both versions share). A 1.18.2 call names it as a class (no interface flag), which the JVM refuses on the interface, so
 * the calls come here ({@code forward/1.18.2/mc-calls.tsv}).
 */
public final class Tags1182 {
    private Tags1182() {}

    /** {@code Tag.empty()}. */
    public static <T> Tag1171<T> empty() {
        return Tag1171.empty();
    }

    /** {@code new Tag(values)}: the values in their order (1.18.2 kept them as a list). */
    public static <T> Tag1171<T> of(Collection<T> values) {
        List<T> list = List.copyOf(values);
        return new Tag1171<>() {
            @Override
            public boolean contains(T value) {
                return list.contains(value);
            }

            @Override
            public List<T> getValues() {
                return list;
            }
        };
    }

    /** {@code tag.getValues()}. */
    public static <T> List<T> getValues(Tag1171<T> tag) {
        return tag.getValues();
    }

    /**
     * {@code TagManager.LoadResult.tags()}: 1.18.2 kept each tag as a {@code Tag} of holders, 1.21.1 as a collection of them (KubeJS reads the item tags
     * being loaded through it). A read-only view.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Map<ResourceLocation, Tag1171<?>> loadResultTags(TagManager.LoadResult<?> result) {
        Map<ResourceLocation, Collection<?>> tags = (Map) result.tags();
        return Maps.transformValues(tags, values -> of((Collection) values));
    }
}
