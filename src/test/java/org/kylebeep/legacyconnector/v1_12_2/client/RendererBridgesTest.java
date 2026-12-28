package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.reflect.Method;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderHorse;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderLlama;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderWither;
import org.junit.jupiter.api.Test;

/**
 * 1.12.2's renderers of horse, llama and wither have no doRender of their own. With one here, a mod's {@code super.doRender(EntityLiving)} reached the
 * bridge method the compiler adds, which called the mod's doRender again without end (Electroblob's Wizardry's spirit horse).
 */
class RendererBridgesTest {
    @Test
    void aModsSuperCallReachesTheBaseClass() {
        for (Class<?> c : new Class<?>[] {RenderHorse.class, RenderLlama.class, RenderWither.class}) {
            for (Method m : c.getDeclaredMethods()) assertFalse(m.getName().equals("doRender"), m.toString());
        }
    }
}
