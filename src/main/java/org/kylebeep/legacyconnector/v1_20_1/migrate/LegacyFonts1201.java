package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import org.kylebeep.legacyconnector.mixin.FontSetProvidersAccess;
import org.lwjgl.PointerBuffer;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FreeType;

/**
 * Fonts a mod builds itself from a TrueType file. 1.20.1 read glyphs with stb_truetype, 1.21.1 reads them with FreeType, and the two differ in what a
 * size means and in where a line's baseline is; the game's own font files were moved along, a mod's drawing code was not.
 */
public final class LegacyFonts1201 {
    /** Where 1.21.1 puts the baseline below the text's y ({@code SheetGlyphInfo.getTop}), and what 1.20.1 took off every glyph ({@code BakedGlyph.render}). */
    private static final float BASELINE = 7.0F, OLD_OFFSET = 3.0F;

    private LegacyFonts1201() {}

    /**
     * 1.20.1's {@code new TrueTypeGlyphProvider(memory, font, height, oversample, shiftX, shiftY, skip)}: the same font file opened with FreeType, drawn as
     * large and as high as stb_truetype drew it. The provider owns the memory, as the old one did.
     */
    public static TrueTypeGlyphProvider trueTypeProvider(ByteBuffer memory, STBTTFontinfo font, float height, float oversample, float shiftX, float shiftY,
            String skip) {
        float scale = STBTruetype.stbtt_ScaleForPixelHeight(font, height);
        float size = emSize(scale, STBTruetype.stbtt_ScaleForMappingEmToPixels(font, 1.0F));
        float ascent;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer up = stack.mallocInt(1), down = stack.mallocInt(1), gap = stack.mallocInt(1);
            STBTruetype.stbtt_GetFontVMetrics(font, up, down, gap);
            ascent = up.get(0) * scale;
        }
        synchronized (FreeTypeUtil.LIBRARY_LOCK) {
            FT_Face face;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer out = stack.mallocPointer(1);
                FreeTypeUtil.assertError(FreeType.FT_New_Memory_Face(FreeTypeUtil.getLibrary(), memory, 0L, out), "Initializing font face");
                face = FT_Face.create(out.get(0));
            }
            FreeTypeUtil.checkError(FreeType.FT_Select_Charmap(face, FreeType.FT_ENCODING_UNICODE), "Find unicode charmap");
            return new TrueTypeGlyphProvider(memory, face, size, oversample, shiftX, shiftY + baselineShift(ascent, oversample), skip);
        }
    }

    /** The em size that draws glyphs at {@code scale} (pixels per font unit): stb takes the height from ascent to descent, FreeType the size of the em. */
    static float emSize(float scale, float scaleOfEmSizeOne) {
        return scale / scaleOfEmSizeOne;
    }

    /**
     * How much further down the glyphs go in 1.20.1 than in 1.21.1: the old baseline lay the font's ascent below y - 3. In whole pixels of the glyph
     * texture, so that a pixel font stays sharp.
     */
    static float baselineShift(float ascent, float oversample) {
        return Math.round((ascent - OLD_OFFSET - BASELINE) * oversample) / oversample;
    }

    /** 1.20.1's {@code FontSet.providers}, a list mods added to without a reload: 1.21.1's list of active providers, made changeable. */
    public static List<GlyphProvider> providers(FontSet fonts) {
        FontSetProvidersAccess access = (FontSetProvidersAccess) fonts;
        List<GlyphProvider> providers = access.legacyconnector$getActiveProviders();
        if (!(providers instanceof ArrayList)) {
            providers = new ArrayList<>(providers);
            access.legacyconnector$setActiveProviders(providers);
        }
        return providers;
    }
}
