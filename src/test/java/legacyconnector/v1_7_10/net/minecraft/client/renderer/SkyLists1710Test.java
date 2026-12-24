package legacyconnector.v1_7_10.net.minecraft.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import org.junit.jupiter.api.Test;

/** A mod's sky renderer finds vanilla's sky meshes in the world renderer's display lists. */
class SkyLists1710Test {
    @Test
    void theWorldRendererHoldsTheSkysLists() throws Exception {
        RenderGlobal renderer = new RenderGlobal();
        int stars = list(renderer, "starGLCallList");
        assertEquals(stars + 1, list(renderer, "glSkyList"));
        assertEquals(stars + 2, list(renderer, "glSkyList2"));
        for (int i = 0; i < 3; i++) assertTrue(GL11.glIsList(stars + i));
    }

    private static int list(RenderGlobal renderer, String name) throws Exception {
        var field = RenderGlobal.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.getInt(renderer);
    }
}
