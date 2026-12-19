package org.kylepitcock.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.ItemRenderer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

/** Verifies {@link ItemRenderer#mcc$isItemToRenderOverridden()} detects reflective overrides of {@code itemToRender}. */
class ItemRendererOverrideTest {
    // the renderer reads the client only on a client dist; other tests leave FMLEnvironment.dist on CLIENT, so this test sets its own side
    private static net.neoforged.api.distmarker.Dist before;

    @org.junit.jupiter.api.BeforeAll
    static void serverSide() throws Exception {
        before = net.neoforged.fml.loading.FMLEnvironment.dist;
        setEnvironmentDist(net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
    }

    @org.junit.jupiter.api.AfterAll
    static void restoreSide() throws Exception {
        setEnvironmentDist(before);
    }

    @SuppressWarnings("removal")
    private static void setEnvironmentDist(net.neoforged.api.distmarker.Dist d) throws Exception {
        var uf = Unsafe.class.getDeclaredField("theUnsafe");
        uf.setAccessible(true);
        Unsafe u = (Unsafe) uf.get(null);
        var field = net.neoforged.fml.loading.FMLEnvironment.class.getDeclaredField("dist");
        u.putObjectVolatile(u.staticFieldBase(field), u.staticFieldOffset(field), d);
    }

    @Test
    void detectsReflectiveItemToRenderOverride() throws Exception {
        ItemRenderer ir = new ItemRenderer();
        assertFalse(ir.mcc$isItemToRenderOverridden());

        var f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Unsafe unsafe = (Unsafe) f.get(null);
        ItemStack dummyStack = (ItemStack) unsafe.allocateInstance(ItemStack.class);

        ItemRenderer.class.getField("itemToRender").set(ir, dummyStack);
        assertTrue(ir.mcc$isItemToRenderOverridden());

        ItemRenderer.class.getField("itemToRender").set(ir, null);
        assertFalse(ir.mcc$isItemToRenderOverridden());
    }
}
