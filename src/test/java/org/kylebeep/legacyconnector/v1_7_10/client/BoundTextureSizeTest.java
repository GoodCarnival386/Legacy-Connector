package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.awt.image.BufferedImage;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The size of a bound texture asked for while mods load, on a thread without a GL context (#310: a mod made its animated tile of a sheet's size). */
class BoundTextureSizeTest {
    @TempDir
    Path jar;
    private ClassLoader before;

    @BeforeEach
    void aJarWithASheet() throws Exception {
        Files.createDirectories(jar.resolve("boundsize"));
        javax.imageio.ImageIO.write(new BufferedImage(512, 128, BufferedImage.TYPE_INT_ARGB), "png", jar.resolve("boundsize/Sheet.png").toFile());
        before = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(new URLClassLoader(new URL[] {jar.toUri().toURL()}, before));
    }

    @AfterEach
    void back() throws Exception {
        ((URLClassLoader) Thread.currentThread().getContextClassLoader()).close();
        Thread.currentThread().setContextClassLoader(before);
    }

    @Test
    void theFileOfASheetBoundByPathAnswers() {
        assertArrayEquals(new int[] {512, 128}, BoundTextureSize.ofFile(null, "/boundsize/Sheet.png"));
    }

    @Test
    void aFileNothingHasGivesNothing() {
        assertNull(BoundTextureSize.ofFile(null, "/boundsize/none.png"));
        assertNull(BoundTextureSize.ofFile(null, null), "nothing bound");
    }

    @Test
    void theVanillaSheetsAreTheOldOnes() {
        assertArrayEquals(new int[] {256, 256}, BoundTextureSize.sheetOf("/terrain.png", () -> "1.4.7"));
        assertArrayEquals(new int[] {256, 256}, BoundTextureSize.sheetOf("/gui/items.png", () -> "1.4.7"));
        assertNull(BoundTextureSize.sheetOf("/terrain.png", () -> "1.5.2"), "an atlas in 1.5");
        assertNull(BoundTextureSize.sheetOf("/boundsize/Sheet.png", () -> "1.4.7"), "a mod's own sheet has the size of its file");
        assertNull(BoundTextureSize.sheetOf(null, () -> "1.7.10"));
    }
}
