package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import org.kylepitcock.legacyconnector.core.LegacyConfig;

/**
 * 1.7.10 mods changed the game's own biomes by writing their fields ({@code biome.temperature = 0.0F; biome.setEnableSnow();}, Wintercraft makes the
 * forests snowy this way). This is the native way to say it: a biome modifier on the modern biome that sets its temperature (which also decides its grass
 * and foliage colour and whether it snows), downfall and precipitation. Only the vanilla biomes a mod changed get one; other biomes are untouched.
 * Config {@code legacy.biomeClimate}.
 */
public record ClimateModifier1710(HolderSet<Biome> biomes, Optional<Float> temperature, Optional<Float> downfall, Optional<Boolean> precipitation) implements BiomeModifier {
    public static final MapCodec<ClimateModifier1710> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.LIST_CODEC.fieldOf("biomes").forGetter(ClimateModifier1710::biomes),
            Codec.FLOAT.optionalFieldOf("temperature").forGetter(ClimateModifier1710::temperature),
            Codec.FLOAT.optionalFieldOf("downfall").forGetter(ClimateModifier1710::downfall),
            Codec.BOOL.optionalFieldOf("precipitation").forGetter(ClimateModifier1710::precipitation)).apply(i, ClimateModifier1710::new));
    public static final DeferredRegister<MapCodec<? extends BiomeModifier>> REGISTER = DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, "legacyconnector");

    static {
        REGISTER.register("climate_1710", () -> CODEC);
    }

    @Override
    public MapCodec<? extends BiomeModifier> codec() {
        return CODEC;
    }

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.MODIFY || !biomes.contains(biome)) return;
        var climate = builder.getClimateSettings();
        temperature.ifPresent(climate::setTemperature);
        downfall.ifPresent(climate::setDownfall);
        precipitation.ifPresent(climate::setHasPrecipitation);
    }

    /** One modifier file per vanilla biome whose climate a legacy mod changed. */
    public static void contribute(Map<String, Supplier<byte[]>> out) {
        if (!LegacyConfig.biomeClimate()) return;
        for (float[] e : BiomeGenBase.mcc$climateEdits()) {
            ResourceLocation id = LegacyEntitySpawns.modernBiome(BiomeGenBase.mcc$biomeOrOcean((int) e[0]));
            if (id == null || !id.getNamespace().equals("minecraft")) continue;
            JsonObject json = new JsonObject();
            json.addProperty("type", "legacyconnector:climate_1710");
            json.addProperty("biomes", id.toString());
            if (e[4] != 0F) json.addProperty("temperature", e[1]);
            if (e[5] != 0F) json.addProperty("downfall", e[2]);
            if (e[6] != 0F) json.addProperty("precipitation", e[3] != 0F);
            byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
            out.put("data/legacyconnector/neoforge/biome_modifier/climate/" + id.getPath() + "_" + (int) e[0] + ".json", () -> bytes);
        }
    }
}
