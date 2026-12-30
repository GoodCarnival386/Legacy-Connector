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
        var json = BannerPattern.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, before).getOrThrow();
        for (int world = 0; world < 2; world++) {
            assertSame(before, OneObjectPerEntry1201.of(BannerPatterns.CREEPER.location(), BannerPattern.DIRECT_CODEC.parse(JsonOps.INSTANCE, json).getOrThrow()));
        }
        assertSame(before, Banners1192.pattern("CREEPER"));
    }

    @Test
    void aPaintingOfAWorldIsTheOneKnownBefore() {
        PaintingVariant before = MigrateContext.registryOrVanilla(Registries.PAINTING_VARIANT).get(PaintingVariants.KEBAB);
        assertNotNull(before);
        var codec = PaintingVariant.DIRECT_CODEC;
        assertSame(before, OneObjectPerEntry1201.of(PaintingVariants.KEBAB.location(),
                codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE, before).getOrThrow()).getOrThrow()));
    }

    /** A registry refuses one object under two names, and a data pack may give the same painting a second name. */
    @Test
    void twoNamesOfTheSamePaintingLoadInEveryWorld() {
        var asset = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("lctest", "twice");
        Object[] first = null;
        for (int world = 0; world < 2; world++) {
            var registry = new net.minecraft.core.MappedRegistry<PaintingVariant>(Registries.PAINTING_VARIANT, com.mojang.serialization.Lifecycle.stable());
            Object[] now = new Object[3];
            int i = 0;
            for (String name : new String[] {"other", "twice", "third"}) {
                var key = net.minecraft.resources.ResourceKey.create(Registries.PAINTING_VARIANT, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("lctest", name));
                var value = OneObjectPerEntry1201.of(key.location(), new PaintingVariant(1, 1, asset));
                registry.register(key, value, net.minecraft.core.RegistrationInfo.BUILT_IN);
                now[i++] = value;
                assertSame(value, registry.get(key));
            }
            if (first == null) first = now;
            else for (i = 0; i < 3; i++) assertSame(first[i], now[i]);
        }
    }

    @Test
    void otherValuesStayThemselves() {
        String a = new String("x"), b = new String("x");
        assertSame(a, OneObjectPerEntry1201.of(a));
        assertSame(b, OneObjectPerEntry1201.of(b));
        assertEquals(a, b);
    }
}
