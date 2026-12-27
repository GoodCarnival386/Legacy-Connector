package org.kylebeep.legacyconnector.v1_16_1.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.kylebeep.legacyconnector.v1_18_2.migrate.Calls1182;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Gui1192;

/**
 * What 1.16.2 changed in the client for a 1.16.1 jar: the text drawing methods took {@link FormattedText} then ({@code FormattedCharSequence} since), the
 * line splitter returned texts, and the camera was an int.
 */
public final class Gui1161 {
    private Gui1161() {}

    private static FormattedCharSequence ordered(Object text) {
        if (text instanceof FormattedCharSequence sequence) return sequence;
        if (text instanceof Component component) return component.getVisualOrderText();
        return Language.getInstance().getVisualOrder((FormattedText) text);
    }

    public static int draw(Font font, PoseStack pose, FormattedText text, float x, float y, int color) {
        if (text instanceof Component component) return Gui1192.draw(font, pose, component, x, y, color);
        return Gui1192.draw(font, pose, ordered(text), x, y, color);
    }

    public static int drawShadow(Font font, PoseStack pose, FormattedText text, float x, float y, int color) {
        if (text instanceof Component component) return Gui1192.drawShadow(font, pose, component, x, y, color);
        return Gui1192.drawShadow(font, pose, ordered(text), x, y, color);
    }

    public static int drawInBatch(Font font, FormattedText text, float x, float y, int color, boolean shadow, Matrix4f matrix, MultiBufferSource buffers,
            boolean seeThrough, int background, int light) {
        return Calls1182.drawInBatch(font, ordered(text), x, y, color, shadow, matrix, buffers, seeThrough, background, light);
    }

    /** 1.16.1's {@code font.split(text, width)}: the wrapped lines as texts (later: as laid out character sequences). */
    public static List<FormattedText> split(Font font, FormattedText text, int width) {
        return font.getSplitter().splitLines(text, width, Style.EMPTY);
    }

    // 1.16.1's GuiComponent.drawString and drawCenteredString were instance methods (1.16.2 made them static): the receiver comes first and is not used
    public static void drawStringFrom(Object self, PoseStack pose, Font font, FormattedText text, int x, int y, int color) {
        Gui1192.drawString(pose, font, ordered(text), x, y, color);
    }

    public static void drawStringFrom(Object self, PoseStack pose, Font font, String text, int x, int y, int color) {
        Gui1192.drawString(pose, font, text, x, y, color);
    }

    public static void drawCenteredStringFrom(Object self, PoseStack pose, Font font, FormattedText text, int x, int y, int color) {
        FormattedCharSequence line = ordered(text);
        Gui1192.drawString(pose, font, line, x - font.width(line) / 2, y, color);
    }

    public static void drawCenteredStringFrom(Object self, PoseStack pose, Font font, String text, int x, int y, int color) {
        Gui1192.drawCenteredString(pose, font, text, x, y, color);
    }

    public static void renderTooltip(Screen screen, PoseStack pose, FormattedText text, int x, int y) {
        if (text instanceof Component component) Gui1192.renderTooltip(screen, pose, component, x, y);
        else Gui1192.renderTooltip(screen, pose, lines(List.of(text)), x, y);
    }

    /** {@code renderTooltip(pose, List<FormattedText>, x, y)}: the same erasure as the later list of character sequences. */
    public static void renderTooltip(Screen screen, PoseStack pose, List<?> texts, int x, int y) {
        Gui1192.renderTooltip(screen, pose, lines(texts), x, y);
    }

    private static List<FormattedCharSequence> lines(List<?> texts) {
        List<FormattedCharSequence> out = new ArrayList<>(texts.size());
        for (Object text : texts) out.add(ordered(text));
        return out;
    }

    /** {@code options.thirdPersonView}: 0 first person, 1 from behind, 2 from the front. */
    public static int thirdPersonView(Options options) {
        return options.getCameraType().ordinal();
    }

    /** Forge 32's {@code keyBinding.getKeyBinding()}: the mapping itself. */
    public static net.minecraft.client.KeyMapping keyBinding(net.neoforged.neoforge.client.extensions.IKeyMappingExtension mapping) {
        return (net.minecraft.client.KeyMapping) mapping;
    }

    /** 1.16.1's {@code Font.renderText(FormattedText, ...)} (private; mods opened it): the line in the batch, and where it ends. */
    public static float renderText(Font font, FormattedText text, float x, float y, int color, boolean shadow, Matrix4f matrix, MultiBufferSource buffers,
                                   boolean seeThrough, int background, int light) {
        drawInBatch(font, text, x, y, color, shadow, matrix, buffers, seeThrough, background, light);
        return x + font.width(ordered(text));
    }
}
