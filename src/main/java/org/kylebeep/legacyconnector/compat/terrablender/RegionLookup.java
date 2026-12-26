package org.kylebeep.legacyconnector.compat.terrablender;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.kylebeep.legacyconnector.mixin.MultiNoiseBiomeSourceAccessor;
import terrablender.worldgen.IExtendedParameterList;

/** The biome TerraBlender's region of a place has at a climate that need not be the place's own. Only loaded with TerraBlender. */
public final class RegionLookup {
    private RegionLookup() {}

    @SuppressWarnings("unchecked")
    public static Holder<Biome> at(MultiNoiseBiomeSource source, Climate.TargetPoint climate, int x, int y, int z) {
        Object list = ((MultiNoiseBiomeSourceAccessor) (Object) source).legacyconnector$parameters();
        return list instanceof IExtendedParameterList<?> regions && regions.isInitialized()
                ? (Holder<Biome>) regions.findValuePositional(climate, x, y, z) : source.getNoiseBiome(climate);
    }
}
