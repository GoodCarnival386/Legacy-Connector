package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** OpenGL gives a vertex the colour that is current at {@code glVertex}; one set later, before {@code glEnd}, is for the vertices after it. */
class BeginEndColors1710Test {
    private static final String RED = "255 0 0", BLACK = "0 0 0";

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** The colours the vertices of {@code draw} are written with. */
    private static List<String> written(Runnable draw) {
        List<String> out = new ArrayList<>();
        VertexConsumer recorder = (VertexConsumer) java.lang.reflect.Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(), new Class<?>[] {VertexConsumer.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("setColor") && args.length == 4 && args[0] instanceof Integer) out.add(args[0] + " " + args[1] + " " + args[2]);
                    if (method.getName().equals("setColor") && args.length == 1) {
                        int c = (Integer) args[0];
                        out.add((c >> 16 & 255) + " " + (c >> 8 & 255) + " " + (c & 255));
                    }
                    return VertexConsumer.class.isAssignableFrom(method.getReturnType()) ? proxy : null;
                });
        RenderContext.beginWorld(new PoseStack(), type -> recorder, 0, OverlayTexture.NO_OVERLAY);
        try {
            RenderContext.setTexture2d(false);
            draw.run();
        } finally {
            RenderContext.end();
        }
        return out;
    }

    private static void quad() {
        GL11.glVertex2f(0, 0);
        GL11.glVertex2f(1, 0);
        GL11.glVertex2f(1, 1);
        GL11.glVertex2f(0, 1);
    }

    @Test
    void aColourSetAfterTheLastVertexIsNotTheirs() {
        assertEquals(List.of(RED, RED, RED, RED), written(() -> {
            GL11.glColor4f(1, 0, 0, 1);
            GL11.glBegin(GL11.GL_QUADS);
            quad();
            GL11.glColor4f(0, 0, 0, 1);
            GL11.glEnd();
        }));
    }

    @Test
    void aColourSetBetweenVerticesIsForTheOnesAfterIt() {
        assertEquals(List.of(RED, RED, BLACK, BLACK), written(() -> {
            GL11.glColor4f(1, 0, 0, 1);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glVertex2f(0, 0);
            GL11.glVertex2f(1, 0);
            GL11.glColor4f(0, 0, 0, 1);
            GL11.glVertex2f(1, 1);
            GL11.glVertex2f(0, 1);
            GL11.glEnd();
        }));
    }

    @Test
    void theNextDrawTakesTheColourLeftBehind() {
        assertEquals(List.of(RED, RED, RED, RED, BLACK, BLACK, BLACK, BLACK), written(() -> {
            GL11.glColor4f(1, 0, 0, 1);
            GL11.glBegin(GL11.GL_QUADS);
            quad();
            GL11.glColor4f(0, 0, 0, 1);
            GL11.glEnd();
            GL11.glBegin(GL11.GL_QUADS);
            quad();
            GL11.glEnd();
        }));
    }
}
