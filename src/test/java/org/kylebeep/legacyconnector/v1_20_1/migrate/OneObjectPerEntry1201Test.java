package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.world.entity.decoration.PaintingVariants;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatterns;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Banners1192;

/** What a mod kept a table over before the first world is what every world answers with. */
class OneObjectPerEntry1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aPatternOfAWorldIsTheOneKnownBefore() {
        BannerPattern before = MigrateContext.registryOrVanilla(Registries.BANNER_PATTERN).get(BannerPatterns.CREEPER);
        assertNotNull(before);
        var codec = OneObjectPerEntry1201.reading(BannerPattern.DIRECT_CODEC);
        var json = codec.encodeStart(JsonOps.INSTANCE, before).getOrThrow();
        for (int world = 0; world < 2; world++) assertSame(before, codec.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertSame(before, Banners1192.pattern("CREEPER"));
    }

    @Test
    void aPaintingOfAWorldIsTheOneKnownBefore() {
        PaintingVariant before = MigrateContext.registryOrVanilla(Registries.PAINTING_VARIANT).get(PaintingVariants.KEBAB);
        assertNotNull(before);
        var codec = OneObjectPerEntry1201.reading(PaintingVariant.DIRECT_CODEC);
        assertSame(before, codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE, before).getOrThrow()).getOrThrow());
    }

    @Test
    void otherValuesStayThemselves() {
        String a = new String("x"), b = new String("x");
        assertSame(a, OneObjectPerEntry1201.of(a));
        assertSame(b, OneObjectPerEntry1201.of(b));
        assertEquals(a, b);
    }
}
