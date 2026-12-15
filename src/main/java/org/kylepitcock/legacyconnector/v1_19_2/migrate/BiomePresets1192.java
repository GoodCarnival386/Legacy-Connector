package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;

/**
 * 1.18.2 / 1.19.2's {@code MultiNoiseBiomeSource.Preset.biomeSource(Registry<Biome>)} (forward stage C): 1.19.4 moved the presets to
 * {@code MultiNoiseBiomeSourceParameterList.Preset} and builds the source from a parameter list over a biome lookup. Mods call it to list the biomes of
 * the overworld or nether preset (biome dictionaries). Vanilla biomes are data driven in 1.21.1 and need not be in the registry the mod passes: a key it
 * lacks gets a stand-alone holder of that key, so the source still names every biome of the preset.
 */
public final class BiomePresets1192 {
    private BiomePresets1192() {}

    public static MultiNoiseBiomeSource biomeSource(MultiNoiseBiomeSourceParameterList.Preset preset, Registry<Biome> registry) {
        HolderGetter<Biome> biomes = new HolderGetter<>() {
            @Override
            public Optional<Holder.Reference<Biome>> get(ResourceKey<Biome> key) {
                Optional<Holder.Reference<Biome>> found = registry == null ? Optional.empty() : registry.getHolder(key);
                if (found.isPresent()) return found;
                return Optional.of(Holder.Reference.createStandAlone(registry != null ? registry.holderOwner() : new net.minecraft.core.HolderOwner<>() {}, key));
            }

            @Override
            public Optional<HolderSet.Named<Biome>> get(TagKey<Biome> tag) {
                return registry == null ? Optional.empty() : registry.getTag(tag);
            }
        };
        return MultiNoiseBiomeSource.createFromList(new MultiNoiseBiomeSourceParameterList(preset, biomes).parameters());
    }
}
