package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.ItemRenderer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemBlock;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraftforge.client.IItemRenderer;
import legacyconnector.v1_7_10.net.minecraftforge.client.MinecraftForgeClient;
import net.minecraft.world.item.ItemDisplayContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.7.10 had blending on when the IItemRenderer of a see-through block drew it held, worn, dropped or framed. */
class HeldBlockBlend1710Test {
    private static net.neoforged.api.distmarker.Dist before;

    // as HeldItemMatrix1710Test: the shim's client reads the game directory, and a renderer asks a real client only on a client dist
    @BeforeAll
    static void game(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(dir);
        org.kylebeep.legacyconnector.GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        var loaderDist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        loaderDist.setAccessible(true);
        if (loaderDist.get(null) == null) loaderDist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        before = net.neoforged.fml.loading.FMLEnvironment.dist;
        setEnvironmentDist(net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
    }

    @org.junit.jupiter.api.AfterAll
    static void restoreSide() throws Exception {
        setEnvironmentDist(before);
    }

    @SuppressWarnings("removal")
    private static void setEnvironmentDist(net.neoforged.api.distmarker.Dist d) throws Exception {
        var uf = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        uf.setAccessible(true);
        sun.misc.Unsafe u = (sun.misc.Unsafe) uf.get(null);
        var field = net.neoforged.fml.loading.FMLEnvironment.class.getDeclaredField("dist");
        u.putObjectVolatile(u.staticFieldBase(field), u.staticFieldOffset(field), d);
    }

    /** What the renderer of a block of {@code pass} finds: {blend, blend afterwards}. */
    private static boolean[] held(int pass) {
        Block block = new Block(Material.glass) {
            @Override
            public int getRenderBlockPass() {
                return pass;
            }
        };
        ItemBlock item = new ItemBlock(block);
        boolean[] seen = new boolean[2];
        boolean[] ran = new boolean[1];
        MinecraftForgeClient.registerItemRenderer(item, new IItemRenderer() {
            @Override
            public boolean handleRenderType(ItemStack stack, ItemRenderType type) {
                return type == ItemRenderType.EQUIPPED;
            }

            @Override
            public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack stack, ItemRendererHelper helper) {
                return false;
            }

            @Override
            public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
                ran[0] = true;
                seen[0] = RenderContext.blendEnabled();
            }
        });
        RenderContext.beginCapture();
        try {
            new ItemRenderer(null).renderItem(null, new ItemStack(item), 0);
            seen[1] = RenderContext.blendEnabled();
        } finally {
            RenderContext.endCapture();
            MinecraftForgeClient.registerItemRenderer(item, null);
        }
        assertTrue(ran[0], "the renderer ran");
        return seen;
    }

    @Test
    void aMobsSeeThroughBlockIsDrawnBlended() {
        boolean[] glass = held(1);
        assertTrue(glass[0], "blending on for a block of render pass 1");
        assertFalse(glass[1], "and off after it");
        assertFalse(held(0)[0], "not for a solid block");
    }

    @Test
    void theGamesHandsAndDropsFollowTheOldCallers() {
        RenderContext.beginCapture();
        try {
            for (var c : new ItemDisplayContext[] {ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                    ItemDisplayContext.HEAD, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED}) {
                Runnable unblend = LegacyItemRenderer.beginBlockBlend(c, 1, true);
                assertNotNull(unblend, c.name());
                assertTrue(RenderContext.blendEnabled(), c.name());
                unblend.run();
                assertFalse(RenderContext.blendEnabled(), c.name() + " restored");
                assertNull(LegacyItemRenderer.beginBlockBlend(c, 0, true), c.name() + " solid");
            }
            // drawn flat on the ground: renderEntityItem did not blend; in a hand ItemRenderer did all the same
            assertNull(LegacyItemRenderer.beginBlockBlend(ItemDisplayContext.GROUND, 1, false));
            Runnable hand = LegacyItemRenderer.beginBlockBlend(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, 1, false);
            assertNotNull(hand);
            hand.run();
            assertNull(LegacyItemRenderer.beginBlockBlend(ItemDisplayContext.GUI, 1, true));
            assertNull(LegacyItemRenderer.beginBlockBlend(ItemDisplayContext.NONE, 1, true));
        } finally {
            RenderContext.endCapture();
        }
    }
}
