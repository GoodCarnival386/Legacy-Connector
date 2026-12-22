package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagEntry;
import org.junit.jupiter.api.Test;

/** 1.16.5-1.18.2's {@code new TagAppender(builder, registry, source)}: what the appender adds is in the mod's own tag builder, in order and with its source. */
class TagAppender1165Test {
    @Test
    void theAppenderWritesIntoTheModsBuilder() {
        TagBuilder1182 builder = new TagBuilder1182();
        var appender = TagEntries1182.appender(builder, null, "m");
        appender.add(TagEntry.element(ResourceLocation.parse("m:chair")));
        appender.addOptionalTag(ResourceLocation.parse("m:tables"));
        assertEquals(List.of("m:chair", "#m:tables?"), builder.stream().map(e -> e.entry().toString()).toList());
        assertEquals(List.of("m", "m"), builder.stream().map(e -> e.source()).toList());
    }
}
