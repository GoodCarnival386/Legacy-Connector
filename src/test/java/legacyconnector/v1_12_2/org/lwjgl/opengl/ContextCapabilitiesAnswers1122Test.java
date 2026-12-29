package legacyconnector.v1_12_2.org.lwjgl.opengl;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/** LWJGL 2 fills each extension flag from the driver; every context the game runs on (3.2 core) has multisample textures. */
class ContextCapabilitiesAnswers1122Test {
    @Test
    void multisampleTexturesAreThere() throws Exception {
        assertTrue(Allocated.of(ContextCapabilities.class).GL_ARB_texture_multisample);
    }
}
