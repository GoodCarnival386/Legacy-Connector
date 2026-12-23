package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_14_4.client.model.Models1144;
import org.kylebeep.legacyconnector.v1_16_5.client.OutlineTexturing1165;
import org.kylebeep.legacyconnector.v1_16_5.migrate.TexEnv1165;

/** The helpers of the members the link check of 2026-12-23 found missing answer as the originals did. */
class MissingMembers1152Test {
    /** Forge 28's {@code ModelLoaderRegistry2.resolveTexture} for the names that need no model. */
    @Test
    void aTextureIsNamedByIdOrByTheFileItIsIn() {
        assertEquals("forge:white", Models1144.resolveTexture((String) null, null).toString());
        assertEquals("mod:block/thing", Models1144.resolveTexture("mod:block/thing", null).toString());
        assertEquals("mod:block/thing", Models1144.resolveTexture("C:\\work\\assets\\mod\\textures\\block\\thing.png", null).toString());
        assertEquals("mod:block/thing", Models1144.resolveTexture("/work/assets/mod/textures/block/thing.png", null).toString());
        assertEquals("minecraft:block/thing", Models1144.resolveTexture("block/thing.png", null).toString());
    }

    private static final class Entry extends LegacyTagEntry1152 {
        private final Object value;

        Entry(Object value) {
            this.value = value;
        }

        @Override
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void build(Collection out) {
            out.add(value);
        }

        @Override
        @SuppressWarnings("rawtypes")
        public void serializeTo(JsonArray array, Function idOf) {
        }
    }

    @Test
    void aTagHoldsWhatItsEntriesAdd() {
        List<Entry> entries = List.of(new Entry("b"), new Entry("a"), new Entry("b"));
        LegacyTag1152<String> tag = new LegacyTag1152<>(ResourceLocation.parse("mod:tag"), entries, true);
        assertEquals(List.of("b", "a"), tag.getValues());
        assertTrue(tag.contains("a"));
        assertFalse(tag.contains("c"));
        assertEquals(entries, tag.getSource());
        assertEquals(List.of(), new LegacyTag1152<String>(ResourceLocation.parse("mod:tag")).getValues());
    }

    /** {@code setupOutline}: the colour is the vertex's (GL_REPLACE of GL_PREVIOUS); {@code teardownOutline}: the texture times the vertex colour. */
    @Test
    void theOutlineTexturingSetsTheTextureEnvironment() {
        OutlineTexturing1165.outlineTexturing().setupRenderState();
        assertEquals(34160, TexEnv1165.get(8960, 8704));
        assertEquals(7681, TexEnv1165.get(8960, 34161));
        assertEquals(34168, TexEnv1165.get(8960, 34176));
        assertEquals(768, TexEnv1165.get(8960, 34192));
        OutlineTexturing1165.outlineTexturing().clearRenderState();
        assertEquals(8448, TexEnv1165.get(8960, 8704));
        assertEquals(8448, TexEnv1165.get(8960, 34161));
        assertEquals(5890, TexEnv1165.get(8960, 34176));
        assertEquals(34168, TexEnv1165.get(8960, 34177));
        assertEquals(34166, TexEnv1165.get(8960, 34178));
        assertEquals(770, TexEnv1165.get(8960, 34194));
    }
}
