package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.VanillaPackResources;
import net.minecraft.server.packs.VanillaPackResourcesBuilder;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.Resource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.RunningGame;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.v1_20_1.migrate.Round12ClientCompat;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyIcons;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyToastSheet;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyWidgets;

/** The old sheets with a resource pack that draws some of the sprites larger: each stays inside its own place. */
class SheetArtTest {
    private static VanillaPackResources vanilla;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        vanilla = new VanillaPackResourcesBuilder().exposeNamespace("minecraft").pushJarResources()
                .build(new PackLocationInfo("vanilla", Component.literal("vanilla"), PackSource.BUILT_IN, Optional.empty()));
    }

    private static NativeImage own(ResourceLocation file) throws IOException {
        var in = vanilla.getResource(PackType.CLIENT_RESOURCES, file);
        assertNotNull(in, file.toString());
        try (var stream = in.get()) {
            return NativeImage.read(stream);
        }
    }

    private interface Body {
        void run() throws Exception;
    }

    /** A game with the real art, the sprites named {@code larger} drawn at {@code times} their size. */
    private static void with(int times, Set<String> larger, Body body) throws Exception {
        try (RunningGame game = new RunningGame()) {
            Allocated.set(game.minecraft, Minecraft.class, "vanillaPackResources", vanilla);
            Allocated.set(game.minecraft, Minecraft.class, "resourceManager", new ReloadableResourceManager(PackType.CLIENT_RESOURCES) {
                @Override
                public Optional<Resource> getResource(ResourceLocation file) {
                    var own = vanilla.getResource(PackType.CLIENT_RESOURCES, file);
                    if (own == null) return Optional.empty();
                    if (larger.stream().noneMatch(name -> file.getPath().equals("textures/gui/sprites/" + name + ".png"))) return Optional.of(new Resource(vanilla, own));
                    return Optional.of(new Resource(vanilla, () -> {
                        try (NativeImage image = own(file); NativeImage big = SheetArt.scaled(image, image.getWidth() * times, image.getHeight() * times)) {
                            return new ByteArrayInputStream(big.asByteArray());
                        }
                    }));
                }
            });
            body.run();
        }
    }

    /** The sheet is {@code plain} with every pixel {@code scale} x {@code scale} times. */
    private static void same(NativeImage plain, NativeImage sheet, int scale, String name) {
        assertEquals(plain.getWidth() * scale, sheet.getWidth(), name);
        assertEquals(plain.getHeight() * scale, sheet.getHeight(), name);
        for (int y = 0; y < sheet.getHeight(); y++) for (int x = 0; x < sheet.getWidth(); x++) {
            if (plain.getPixelRGBA(x / scale, y / scale) != sheet.getPixelRGBA(x, y)) assertEquals(plain.getPixelRGBA(x / scale, y / scale), sheet.getPixelRGBA(x, y), name + " at " + x + "," + y);
        }
    }

    @Test
    void aPackWithLargerSpritesGivesALargerSheetWithTheSamePlaces() throws Exception {
        NativeImage[] plain = new NativeImage[2];
        with(1, Set.of(), () -> {
            plain[0] = LegacyIcons.compose();
            plain[1] = LegacyWidgets.compose();
        });
        try (NativeImage icons = plain[0]; NativeImage widgets = plain[1]) {
            assertEquals(256, icons.getWidth());
            try (NativeImage heart = own(ResourceLocation.withDefaultNamespace("textures/gui/sprites/hud/heart/full.png"))) {
                for (int y = 0; y < 9; y++) for (int x = 0; x < 9; x++) assertEquals(heart.getPixelRGBA(x, y), icons.getPixelRGBA(52 + x, y));
            }
            // the pack changes a few sprites only: the others grow with the sheet
            Set<String> larger = Set.of("hud/heart/full", "hud/heart/container", "hud/food_full", "widget/button", "icon/language");
            for (int times : new int[] {2, 4}) with(times, larger, () -> {
                try (NativeImage sheet = LegacyIcons.compose()) {
                    same(icons, sheet, times, "icons");
                }
                try (NativeImage sheet = LegacyWidgets.compose()) {
                    same(widgets, sheet, times, "widgets");
                }
            });
        }
    }

    @Test
    void theToastsAndTheBundleSheetKeepTheirPlacesToo() throws Exception {
        var made = new java.util.HashMap<ResourceLocation, NativeImage>();
        var plain = new java.util.HashMap<ResourceLocation, NativeImage>();
        Body all = () -> {
            try (AutoCloseable sheets = ComposedSheets.forTests(made::put)) {
                LegacyToastSheet.ensure();
                Round12ClientCompat.ensureOriginalBundle();
            }
        };
        with(1, Set.of(), all);
        plain.putAll(made);
        made.clear();
        with(2, new HashSet<>(Set.of("toast/recipe", "toast/tree", "container/bundle/slot", "container/bundle/background")), all);
        assertEquals(2, made.size());
        made.forEach((name, sheet) -> same(plain.get(name), sheet, 2, name.toString()));
        plain.values().forEach(NativeImage::close);
        made.values().forEach(NativeImage::close);
    }
}
