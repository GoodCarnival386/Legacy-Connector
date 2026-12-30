package legacyconnector.v1_7_10.mcp.mobius.waila.overlay;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * The state Waila (HWYLA 1.8.26, {@code DecoratorRenderer}) drew block decorators in. Through the shim's GL, whose state every legacy version shares,
 * so this serves each of them.
 */
public final class DecoratorState {
    private DecoratorState() {}

    /** Draws each decorator in a matrix of its own; one that throws does not keep the next from drawing. */
    public static <D> void draw(List<D> decorators, Consumer<D> draw, BiConsumer<D, Throwable> failed) {
        GL11.glPushAttrib(8256);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        try {
            for (D decorator : decorators) {
                GL11.glPushMatrix();
                try {
                    draw.accept(decorator);
                } catch (RuntimeException | LinkageError e) {
                    failed.accept(decorator, e);
                } finally {
                    GL11.glPopMatrix();
                }
            }
        } finally {
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glPopAttrib();
            GL11.glDepthMask(true); // Waila left it off, which the attributes it pushed do not hold
        }
    }
}
