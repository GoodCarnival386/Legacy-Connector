package legacyconnector.v1_7_10.codechicken.nei.scroll;

import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.gui.ScaledResolution;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11Guard;

/** Clipping to a box of the GUI. Boxes nest: an inner one shows only where the outer one does. */
public class GuiHelper {
    private static final int SCISSOR_TEST = 3089, MODELVIEW_MATRIX = 2982;
    private static final Deque<int[]> BOXES = new ArrayDeque<>();
    private static final FloatBuffer MATRIX = org.lwjgl.BufferUtils.createFloatBuffer(16);

    public static void useScissor(int x, int y, int width, int height, Runnable drawing) {
        pushScissorFrame(x, y, width, height);
        try {
            drawing.run();
        } finally {
            popScissorFrame();
        }
    }

    public static void pushScissorFrame(int x, int y, int width, int height) {
        int[] box = onScreen(x, y, width, height);
        int[] shown = clip(BOXES.peek(), box);
        if (BOXES.isEmpty()) GL11.glEnable(SCISSOR_TEST);
        apply(shown);
        BOXES.push(shown);
    }

    public static void popScissorFrame() {
        BOXES.pop();
        if (BOXES.isEmpty()) GL11.glDisable(SCISSOR_TEST);
        else apply(BOXES.peek());
    }

    /** What of a box shows inside another (null: the whole screen); nothing at all is a box without a size. */
    static int[] clip(int[] outer, int[] box) {
        int left = Math.max(0, box[0]), top = Math.max(0, box[1]), right = box[0] + box[2], bottom = box[1] + box[3];
        if (outer != null) {
            left = Math.max(left, outer[0]);
            top = Math.max(top, outer[1]);
            right = Math.min(right, outer[0] + outer[2]);
            bottom = Math.min(bottom, outer[1] + outer[3]);
        }
        return new int[] {left, top, Math.max(0, right - left), Math.max(0, bottom - top)};
    }

    /** The box in GUI pixels of the screen: moved and scaled as the matrix moves and scales what is drawn. */
    private static int[] onScreen(int x, int y, int width, int height) {
        MATRIX.clear();
        GL11.glGetFloat(MODELVIEW_MATRIX, MATRIX);
        float scaleX = MATRIX.get(0), scaleY = MATRIX.get(5);
        return new int[] {(int) (x * scaleX + MATRIX.get(12)), (int) (y * scaleY + MATRIX.get(13)), (int) (width * scaleX), (int) (height * scaleY)};
    }

    private static void apply(int[] box) {
        Minecraft mc = Minecraft.getMinecraft();
        int screenWidth = Minecraft.mcc$get$displayWidth(mc), screenHeight = Minecraft.mcc$get$displayHeight(mc);
        int scale = new ScaledResolution(mc, screenWidth, screenHeight).getScaleFactor();
        GL11Guard.glScissor(box[0] * scale, screenHeight - (box[1] + box[3]) * scale, box[2] * scale, box[3] * scale);
    }
}
