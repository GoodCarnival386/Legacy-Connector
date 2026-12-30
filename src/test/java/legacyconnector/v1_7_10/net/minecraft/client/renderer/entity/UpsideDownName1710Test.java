package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import java.util.ArrayList;
import java.util.List;
import org.kylebeep.legacyconnector.client.renderoracle.RenderTrace;

/** RendererLivingEntity.rotateCorpse of 1.7.10 (bytecode 70-136): a living entity named Dinnerbone or Grumm stands on its head. */
class UpsideDownName1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static class Probe extends RendererLivingEntity {
        public Probe() {
            super(null, 0);
        }

        @Override
        public legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.Entity entity) {
            return null;
        }
    }

    public static class Named extends legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig {
        Named() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public String getCommandSenderName() {
            return "Dinnerbone";
        }
    }

    private static Object trace(String method) throws Exception {
        var m = RenderTrace.class.getDeclaredMethod(method);
        m.setAccessible(true);
        return m.invoke(null);
    }

    @Test
    void dinnerboneIsTurnedOver() throws Exception {
        Probe renderer = Allocated.of(Probe.class);
        Named entity = Allocated.of(Named.class);
        List<String> calls = new ArrayList<>();
        trace("start");
        try {
            renderer.rotateCorpse(entity, 0, 0, 0);
        } finally {
            for (Object op : (List<?>) trace("stop")) calls.add(((RenderTrace.Op) op).name());
        }
        assertEquals(List.of("GL11.glTranslatef", "GL11.glRotatef"), calls);
    }
}
