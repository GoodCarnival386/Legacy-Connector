package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import java.util.ArrayList;
import java.util.List;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** RendererLivingEntity.doRender of 1.7.10 (bytecode 570-578): the armour glint scrolls with ticksExisted plus the partial tick. */
class PassGlintScroll1710Test {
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

    /** The texture matrix at each of the two glint draws. */
    private static List<String> glintAt(float partialTicks) throws Exception {
        var pig = Allocated.of(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig.class);
        var modern = Allocated.of(net.minecraft.world.entity.monster.Spider.class);
        modern.tickCount = 10;
        pig.mcc$entity = modern;
        List<String> matrices = new ArrayList<>();
        Probe renderer = Allocated.of(Probe.class);
        renderer.renderPassModel = new legacyconnector.v1_7_10.net.minecraft.client.model.ModelBase() {
            @Override
            public void render(legacyconnector.v1_7_10.net.minecraft.entity.Entity e, float a, float b, float c, float d, float f, float g) {
                matrices.add(textureMatrix());
            }
        };
        renderer.mcc$finishPass(15, pig, 0, 0, 0, 0, 0, 0, 0.0625F, partialTicks);
        return matrices;
    }

    private static String textureMatrix() {
        try {
            var st = RenderContext.class.getDeclaredMethod("st");
            st.setAccessible(true);
            Object state = st.invoke(null);
            var field = state.getClass().getDeclaredField("textureMatrix");
            field.setAccessible(true);
            return String.valueOf(field.get(state));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void theGlintMovesBetweenTicks() throws Exception {
        assertNotEquals(glintAt(0.0F), glintAt(0.5F));
    }
}
