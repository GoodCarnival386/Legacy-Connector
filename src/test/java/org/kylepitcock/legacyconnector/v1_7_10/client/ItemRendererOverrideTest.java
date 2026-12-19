package org.kylepitcock.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.ItemRenderer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

/** Verifies {@link ItemRenderer#mcc$isItemToRenderOverridden()} detects reflective overrides of {@code itemToRender}. */
class ItemRendererOverrideTest {
    /**
     * ItemRenderer builds a RenderBlocks, which reads the client when the distribution is the client. Other tests of the same JVM set the
     * distribution and FML's paths or leave them unset, so the result depended on the test order: this test runs as a dedicated server
     * (RenderBlocks then needs no client) and restores the distribution afterwards.
     */
    private static void setDist(net.neoforged.api.distmarker.Dist d) throws Exception {
        var uf = Unsafe.class.getDeclaredField("theUnsafe");
        uf.setAccessible(true);
        Unsafe u = (Unsafe) uf.get(null);
        var field = net.neoforged.fml.loading.FMLEnvironment.class.getDeclaredField("dist");
        u.putObjectVolatile(u.staticFieldBase(field), u.staticFieldOffset(field), d);
    }

    @Test
    void detectsReflectiveItemToRenderOverride() throws Exception {
        var before = net.neoforged.fml.loading.FMLEnvironment.dist;
        setDist(net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        try {
            check();
        } finally {
            setDist(before);
        }
    }

    private static void check() throws Exception {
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
