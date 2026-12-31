package legacyconnector.v1_12_2.net.minecraft.util;

import java.awt.image.BufferedImage;
import java.io.File;
import legacyconnector.v1_12_2.net.minecraft.client.shader.Framebuffer;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation;

/** Screenshots of a framebuffer (the game's main one when null): read back from the modern render target. Render thread only. */
public class ScreenShotHelper {
    private ScreenShotHelper() {
    }

    private static com.mojang.blaze3d.pipeline.RenderTarget mcc$target(Framebuffer buffer) {
        var target = buffer == null ? null : buffer.mcc$target();
        return target != null ? target : net.minecraft.client.Minecraft.getInstance().getMainRenderTarget();
    }

    /** Saves a screenshot under {@code screenshots/} of the game directory (the name is the date when null); the chat message to show. */
    public static ITextComponent saveScreenshot(File gameDirectory, int width, int height, Framebuffer buffer) {
        return saveScreenshot(gameDirectory, null, width, height, buffer);
    }

    public static ITextComponent saveScreenshot(File gameDirectory, String screenshotName, int width, int height, Framebuffer buffer) {
        return mcc$save(gameDirectory, screenshotName, () -> createScreenshot(width, height, buffer));
    }

    /** Written at once, as 1.12 did (the modern game writes on another thread and says so later): the mods' event first, which may change the file or say no. */
    static ITextComponent mcc$save(File gameDirectory, String screenshotName, java.util.function.Supplier<BufferedImage> picture) {
        try {
            File directory = new File(gameDirectory, "screenshots");
            directory.mkdir();
            BufferedImage image = picture.get();
            File file = (screenshotName == null ? mcc$dated(directory) : new File(directory, screenshotName)).getCanonicalFile();
            var event = legacyconnector.v1_12_2.net.minecraftforge.client.ForgeHooksClient.onScreenshot(image, file);
            if (event.isCanceled()) return event.getCancelMessage();
            file = event.getScreenshotFile();
            javax.imageio.ImageIO.write(image, "png", file);
            ITextComponent link = new TextComponentString(file.getName());
            link.getStyle().setClickEvent(new legacyconnector.v1_12_2.net.minecraft.util.text.event.ClickEvent(
                    legacyconnector.v1_12_2.net.minecraft.util.text.event.ClickEvent.Action.OPEN_FILE, file.getAbsolutePath()));
            link.getStyle().setUnderlined(true);
            if (event.getResultMessage() != null) return event.getResultMessage();
            return new TextComponentTranslation("screenshot.success", link);
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.12.2").warn("Couldn't save screenshot", e);
            return new TextComponentTranslation("screenshot.failure", e.getMessage());
        }
    }

    /** {@code <yyyy-MM-dd_HH.mm.ss>.png}, with {@code _2}, {@code _3}... while there is one of that name. */
    private static File mcc$dated(File directory) {
        String date = new java.text.SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new java.util.Date());
        for (int i = 1;; i++) {
            File file = new File(directory, date + (i == 1 ? "" : "_" + i) + ".png");
            if (!file.exists()) return file;
        }
    }

    /** The framebuffer's pixels as an image (alpha dropped, as 1.12's was opaque). */
    public static BufferedImage createScreenshot(int width, int height, Framebuffer framebufferIn) {
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(mcc$target(framebufferIn))) {
            int w = image.getWidth();
            int h = image.getHeight();
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int abgr = image.getPixelRGBA(x, y);
                    int r = abgr & 0xFF;
                    int g = abgr >> 8 & 0xFF;
                    int b = abgr >> 16 & 0xFF;
                    out.setRGB(x, y, r << 16 | g << 8 | b);
                }
            }
            return out;
        }
    }
}
