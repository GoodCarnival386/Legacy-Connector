package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import com.google.gson.JsonArray;
import java.util.AbstractSet;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagLoader;
import org.kylepitcock.legacyconnector.v1_17_1.migrate.Tag1171;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.TagBuilder1182;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.TagEntries1182;

/**
 * 1.14 and 1.15's {@code Tag.Builder} and {@code Tag.Entry} calls on the later stages' {@link TagBuilder1182}: entries had no source pack yet, and a builder
 * took the blocks and items themselves ({@link LegacyTagValues1152}).
 */
public final class Tags1152 {
    /** The source name of an entry 1.15 code added (1.16 introduced the names; they only appear in messages). */
    private static final String SOURCE = "legacyconnector";

    private Tags1152() {}

    /** {@code entry.serializeTo(array, idOf)} on any entry. */
    @SuppressWarnings("rawtypes")
    public static void serializeTo(TagEntry entry, JsonArray array, Function idOf) {
        if (entry instanceof LegacyTagEntry1152 own) own.serializeTo(array, idOf);
        else TagEntries1182.serializeTo(entry, array);
    }

    /** The private set {@code Tag.Builder.values}: the builder's entries, changes go to the builder. */
    public static Set<TagEntry> values(TagBuilder1182 builder) {
        return new AbstractSet<>() {
            @Override
            public Iterator<TagEntry> iterator() {
                Iterator<TagLoader.EntryWithSource> it = builder.iterator();
                return new Iterator<>() {
                    @Override
                    public boolean hasNext() {
                        return it.hasNext();
                    }

                    @Override
                    public TagEntry next() {
                        return it.next().entry();
                    }

                    @Override
                    public void remove() {
                        it.remove();
                    }
                };
            }

            @Override
            public int size() {
                return builder.size();
            }

            @Override
            public boolean add(TagEntry entry) {
                if (contains(entry)) return false;
                builder.add(entry, SOURCE);
                return true;
            }
        };
    }

    public static TagBuilder1182 add(TagBuilder1182 builder, TagEntry entry) {
        return builder.add(entry, SOURCE);
    }

    public static TagBuilder1182 addValue(TagBuilder1182 builder, Object value) {
        return builder.add(new LegacyTagValues1152(List.of(value)), SOURCE);
    }

    public static TagBuilder1182 addValues(TagBuilder1182 builder, Object[] values) {
        return builder.add(new LegacyTagValues1152(List.of(values)), SOURCE);
    }

    public static TagBuilder1182 addAll(TagBuilder1182 builder, Collection<?> values) {
        return builder.add(new LegacyTagValues1152(values), SOURCE);
    }

    public static TagBuilder1182 addTag(TagBuilder1182 builder, ResourceLocation id) {
        return builder.addTag(id, SOURCE);
    }

    public static TagBuilder1182 addTag(TagBuilder1182 builder, Tag1171<?> tag) {
        return builder.addTag(LegacyTagWrapper1152.id(tag), SOURCE);
    }

    /** {@code keepOrder(boolean)}: entries always keep their order now. */
    public static TagBuilder1182 keepOrder(TagBuilder1182 builder, boolean ordered) {
        return builder;
    }
}
