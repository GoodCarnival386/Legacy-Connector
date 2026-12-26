package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.font.GlyphProvider;
import java.util.List;
import net.minecraft.client.gui.font.FontSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The providers a {@link FontSet} asks for glyphs: 1.20.1's {@code providers} list, which mods filled themselves ({@code LegacyFonts1201}). */
@Mixin(FontSet.class)
public interface FontSetProvidersAccess {
    @Accessor("activeProviders") List<GlyphProvider> legacyconnector$getActiveProviders();

    @Accessor("activeProviders") void legacyconnector$setActiveProviders(List<GlyphProvider> providers);
}
