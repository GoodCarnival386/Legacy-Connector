package org.kylebeep.legacyconnector.v1_15_2.world;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import org.kylebeep.legacyconnector.v1_15_2.migrate.Biomes1152;
import org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyLevelType1152;
import org.kylebeep.legacyconnector.v1_16_5.world.Biomes1165;
import org.kylebeep.legacyconnector.v1_16_5.world.OverworldBiomeSource1165;

/**
 * 1.15's {@code OverworldBiomeSource(settings)}: the 1.16 stand-in made from the settings' seed and world type.
 * <p>A mod's subclass (Biomes O' Plenty's) answers biomes of its own, and the list its super class made never held them: 1.15 decorated whatever biome a
 * chunk had. 1.21.1 decorates a chunk and starts structures only for the biomes a source names, so what the subclass answers is named too.
 */
public class LegacyOverworldSource1152 extends OverworldBiomeSource1165 {
    public LegacyOverworldSource1152(LegacyOverworldSourceSettings1152 settings) {
        super(settings.getSeed(), false, settings.getGeneratorType() == LegacyLevelType1152.LARGE_BIOMES, Biomes1152.registry());
    }

    private volatile Set<Holder<Biome>> all;

    @Override
    public Set<Holder<Biome>> possibleBiomes() {
        if (getClass() == LegacyOverworldSource1152.class) return super.possibleBiomes();
        Set<Holder<Biome>> known = all;
        if (known == null) {
            known = new LinkedHashSet<>();
            for (Holder<Biome> h : told()) known.add(Biomes1165.holder(h.value()));
            for (Biome b : LegacyBiomeSource1152.sampled(getClass(), (x, y, z) -> getNoiseBiome(x, y, z, Climate.empty()).value())) known.add(Biomes1165.holder(b));
            all = known;
        }
        return known;
    }

    /** 1.15's field: the biomes this class itself gave its constructor (a subclass reads it before it can answer for a cell). */
    Set<Holder<Biome>> told() {
        return super.possibleBiomes();
    }

    /** 1.15's question, for a subclass's super call. */
    public Biome getNoiseBiome(int x, int y, int z) {
        return Biomes1165.getNoiseBiome(this, x, y, z);
    }
}
