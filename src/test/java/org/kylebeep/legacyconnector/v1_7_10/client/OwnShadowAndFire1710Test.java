package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.Render;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The game draws an entity's shadow and flames exactly when the base {@code doRenderShadowAndFire} is reached. */
class OwnShadowAndFire1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    abstract static class Any extends Render {
        Any() {
            super();
        }
    }

    abstract static class Plain extends Any {}

    abstract static class None extends Any {
        @Override
        public void doRenderShadowAndFire(Entity entity, double x, double y, double z, float yaw, float partialTicks) {}
    }

    abstract static class OfNone extends None {}

    abstract static class More extends Any {
        @Override
        public void doRenderShadowAndFire(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
            if (x > 0) super.doRenderShadowAndFire(entity, x, y, z, yaw, partialTicks);
        }
    }

    abstract static class Fails extends Any {
        @Override
        public void doRenderShadowAndFire(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
            super.doRenderShadowAndFire(entity, x, y, z, yaw, partialTicks);
            throw new IllegalStateException("test");
        }
    }

    private static boolean draws(Class<? extends Render> type, double x) throws Exception {
        return Render.mcc$shadowAndFire(Allocated.of(made(type)), null, x, 0, 0, 0, 0);
    }

    /** The abstract class with the rest filled in: nothing of it is called. */
    @SuppressWarnings("unchecked")
    private static <T> Class<T> made(Class<T> type) throws ClassNotFoundException {
        return (Class<T>) Class.forName(type.getName() + "Made");
    }

    @Test
    void whoHasAMethodOfItsOwn() throws Exception {
        assertFalse(Render.mcc$ownShadowAndFire(Allocated.of(PlainMade.class)));
        assertTrue(Render.mcc$ownShadowAndFire(Allocated.of(NoneMade.class)));
        assertTrue(Render.mcc$ownShadowAndFire(Allocated.of(OfNoneMade.class)));
        assertTrue(Render.mcc$ownShadowAndFire(Allocated.of(MoreMade.class)));
    }

    @Test
    void theBaseMethodDecides() throws Exception {
        assertTrue(draws(Plain.class, 1));
        assertFalse(draws(None.class, 1));
        assertFalse(draws(OfNone.class, 1));
        assertTrue(draws(More.class, 1));
        assertFalse(draws(More.class, -1));
        assertThrows(IllegalStateException.class, () -> draws(Fails.class, 1));
        assertFalse(draws(None.class, 1), "one that failed leaves nothing behind");
    }

    static class PlainMade extends Plain {
        @Override
        public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {}

        @Override
        public legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation getEntityTexture(Entity entity) {
            return null;
        }
    }

    static class NoneMade extends None {
        @Override
        public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {}

        @Override
        public legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation getEntityTexture(Entity entity) {
            return null;
        }
    }

    static class OfNoneMade extends OfNone {
        @Override
        public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {}

        @Override
        public legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation getEntityTexture(Entity entity) {
            return null;
        }
    }

    static class MoreMade extends More {
        @Override
        public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {}

        @Override
        public legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation getEntityTexture(Entity entity) {
            return null;
        }
    }

    static class FailsMade extends Fails {
        @Override
        public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {}

        @Override
        public legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation getEntityTexture(Entity entity) {
            return null;
        }
    }
}
