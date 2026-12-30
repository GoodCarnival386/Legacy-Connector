package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** RendererLivingEntity.doRender of 1.7.10 (bytecode 164-268): a seated rider's body is turned with its mount. */
class RidingBodyYaw1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static class Probe extends RendererLivingEntity {
        float bodyYaw;

        public Probe() {
            super(null, 0);
        }

        @Override
        public void rotateCorpse(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, float age, float yaw, float partialTicks) {
            bodyYaw = yaw;
            throw new Stop();
        }

        @Override
        public legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.Entity entity) {
            return null;
        }
    }

    private static final class Stop extends RuntimeException {
    }

    @Test
    void aRidersBodyFollowsItsMount() throws Exception {
        var mount = Allocated.of(net.minecraft.world.entity.monster.Spider.class);
        var rider = Allocated.of(net.minecraft.world.entity.monster.Skeleton.class);
        rider.yHeadRot = rider.yHeadRotO = 100.0F;
        Allocated.set(rider, net.minecraft.world.entity.Entity.class, "vehicle", mount);
        var legacy = Allocated.of(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig.class);
        legacy.mcc$entity = rider;
        Probe renderer = Allocated.of(Probe.class);
        renderer.mainModel = new legacyconnector.v1_7_10.net.minecraft.client.model.ModelBase() {};
        try {
            renderer.doRender((legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase) legacy, 0, 0, 0, 0, 1.0F);
        } catch (Stop e) {
            // the rest of the draw needs a game
        }
        // 100 to the side of the mount: held to 85, then a fifth of it given back to the body
        assertEquals(32.0F, renderer.bodyYaw, 1.0E-3F);
    }
}
