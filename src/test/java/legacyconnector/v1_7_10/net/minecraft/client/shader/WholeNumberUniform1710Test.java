package legacyconnector.v1_7_10.net.minecraft.client.shader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.shaders.AbstractUniform;
import org.junit.jupiter.api.Test;

/** A uniform of one whole number takes the first of the four it is handed: the old set looked at its type (read from its bytecode). */
class WholeNumberUniform1710Test {
    private static final class Noting extends AbstractUniform {
        String asked = "";

        @Override
        public void set(int x, int y, int z, int w) {
            asked += "all four";
        }

        @Override
        public void setSafe(int x, int y, int z, int w) {
            asked += "as many as it has, from " + x;
        }
    }

    @Test
    void onlyAsManyAsTheUniformHasAreWritten() {
        var modern = new Noting();
        new ShaderUniform("FogMode", 0, 1, null, modern).set(9729, 0, 0, 0);
        assertEquals("as many as it has, from 9729", modern.asked);
    }
}
