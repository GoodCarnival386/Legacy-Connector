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
            if ((plain.getPixelRGBA(x / scale, y / scale) | sheet.getPixelRGBA(x, y)) >>> 24 == 0) continue; // the colour of nothing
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

    /** The enchanting table's sheet and those of Beta. */
    @Test
    void theOtherOldSheetsGrowToo() throws Exception {
        Set<String> larger = Set.of("container/enchanting_table/level_1", "container/furnace/lit_progress", "widget/button", "hud/heart/full");
        var plain = new java.util.HashMap<String, NativeImage>();
        with(1, Set.of(), () -> {
            for (String name : SHEETS) plain.put(name, sheet(name));
        });
        for (String name : SHEETS) assertEquals(256, plain.get(name).getWidth(), name);
        try (NativeImage own = own(ResourceLocation.withDefaultNamespace("textures/gui/sprites/container/enchanting_table/level_2.png"))) {
            for (int y = 0; y < own.getHeight(); y++) for (int x = 0; x < own.getWidth(); x++) assertEquals(own.getPixelRGBA(x, y), plain.get("enchanting").getPixelRGBA(16 + x, 223 + y));
        }
        with(2, larger, () -> {
            for (String name : SHEETS) try (NativeImage sheet = sheet(name)) {
                same(plain.get(name), sheet, 2, name);
            }
        });
        plain.values().forEach(NativeImage::close);
    }

    /** What a legacy screen binds by the game's old name is made of the packs' art, and without a pack it is the sheet the layer ships. */
    @Test
    void screensBoundByTheirOldNameFollowThePacks() throws Exception {
        var shipped = new java.util.HashMap<String, java.util.function.Supplier<byte[]>>();
        org.kylebeep.legacyconnector.v1_7_10.client.LegacyScreensForTests.shipped(shipped, vanilla);
        String[] bound = {"container/furnace", "container/brewing_stand", "container/anvil", "container/enchanting_table", "container/horse", "container/beacon",
                "container/villager", "book", "achievement/achievement_background"};
        Set<String> larger = Set.of("container/furnace/lit_progress", "container/brewing_stand/bubbles", "container/anvil/error", "container/enchanting_table/level_1",
                "container/horse/saddle_slot", "container/beacon/confirm", "container/villager/out_of_stock", "widget/page_forward", "toast/advancement");
        var plain = new java.util.HashMap<ResourceLocation, NativeImage>();
        var large = new java.util.HashMap<ResourceLocation, NativeImage>();
        for (var made : java.util.List.of(plain, large)) with(made == plain ? 1 : 2, made == plain ? Set.of() : larger, () -> {
            try (AutoCloseable sheets = ComposedSheets.forTests(made::put)) {
                for (String name : bound) {
                    var at = org.kylebeep.legacyconnector.v1_7_10.client.TextureLocations.modern("minecraft", "textures/gui/" + name + ".png");
                    assertNotNull(made.get(at), name + " is made when it is bound, as " + at);
                }
            }
        });
        assertEquals(bound.length, plain.size());
        plain.forEach((at, sheet) -> {
            try (NativeImage own = NativeImage.read(new ByteArrayInputStream(shipped.get("assets/minecraft/" + at.getPath()).get()))) {
                same(own, sheet, 1, at.toString());
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            same(sheet, large.get(at), 2, at.toString());
        });
        plain.values().forEach(NativeImage::close);
        large.values().forEach(NativeImage::close);
    }

    private static final String[] SHEETS = {"enchanting", "/gui/furnace.png", "/gui/gui.png", "/gui/icons.png"};

    private static NativeImage sheet(String name) throws Exception {
        if (name.equals("enchanting")) {
            var made = new NativeImage[1];
            try (AutoCloseable sheets = ComposedSheets.forTests((at, image) -> made[0] = image)) {
                org.kylebeep.legacyconnector.v1_7_10.client.TextureLocations.modern("minecraft", "textures/gui/container/enchanting_table.png");
            }
            return made[0];
        }
        var out = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(org.kylebeep.legacyconnector.vb1_7_3.client.ClientGuiB173.guiSheet(name), "png", out);
        return NativeImage.read(new ByteArrayInputStream(out.toByteArray()));
    }

    /** A game whose packs hold one picture with its .mcmeta for one sprite, and nothing else. */
    private static NativeImage button(NativeImage image, String meta) throws Exception {
        var sheet = new NativeImage[1];
        byte[] png = image.asByteArray();
        try (RunningGame game = new RunningGame()) {
            Allocated.set(game.minecraft, Minecraft.class, "vanillaPackResources", vanilla);
            Allocated.set(game.minecraft, Minecraft.class, "resourceManager", new ReloadableResourceManager(PackType.CLIENT_RESOURCES) {
                @Override
                public Optional<Resource> getResource(ResourceLocation file) {
                    return Optional.of(new Resource(vanilla, () -> new ByteArrayInputStream(png),
                            () -> net.minecraft.server.packs.resources.ResourceMetadata.fromJsonStream(new ByteArrayInputStream(meta.getBytes(java.nio.charset.StandardCharsets.UTF_8)))));
                }
            });
            sheet[0] = SheetArt.compose(256, 256, 1, art -> art.put("widget/button", 0, 66));
        }
        return sheet[0];
    }

    /** A pack may draw a button as a small picture whose edges stay and whose middle repeats. */
    @Test
    void aSmallButtonIsSpreadAsTheGameSpreadsIt() throws Exception {
        try (NativeImage small = new NativeImage(20, 20, false)) {
            for (int y = 0; y < 20; y++) for (int x = 0; x < 20; x++) small.setPixelRGBA(x, y, 0xFF000000 | x << 8 | y);
            try (NativeImage sheet = button(small, "{\"gui\":{\"scaling\":{\"type\":\"nine_slice\",\"width\":20,\"height\":20,\"border\":3}}}")) {
                assertEquals(256, sheet.getWidth());
                for (int y = 0; y < 20; y++) for (int x = 0; x < 200; x++) {
                    int from = x < 3 ? x : x >= 197 ? x - 180 : 3 + (x - 3) % 14;
                    assertEquals(0xFF000000 | from << 8 | y, sheet.getPixelRGBA(x, 66 + y), x + "," + y);
                }
            }
        }
    }

    /** Only an animation is a strip of frames; the rest of a tall picture belongs to it. */
    @Test
    void onlyAnAnimationIsCutToItsFirstFrame() throws Exception {
        try (NativeImage tall = new NativeImage(200, 40, false)) {
            for (int y = 0; y < 40; y++) for (int x = 0; x < 200; x++) tall.setPixelRGBA(x, y, 0xFF000000 | y);
            try (NativeImage whole = button(tall, "{}"); NativeImage first = button(tall, "{\"animation\":{\"height\":20}}")) {
                assertEquals(0xFF000000 | 38, whole.getPixelRGBA(0, 66 + 19));
                assertEquals(0xFF000000 | 19, first.getPixelRGBA(0, 66 + 19));
            }
        }
    }
}
