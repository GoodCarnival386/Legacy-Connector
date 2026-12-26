package org.kylebeep.legacyconnector.v1_6_4.bridge;

import legacyconnector.v1_6_4.cpw.mods.fml.common.ITickHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.common.FMLCommonHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.relauncher.Side;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks;

/** What the loader's {@code Client125} pass puts in place of calls in 1.2.5 jars. */
public final class Client125Calls {
    private Client125Calls() {}

    /** {@code FMLCommonHandler.registerTickHandler} of a client build: one registration for both sides, world ticks in the client's form. */
    public static void registerTickHandler(FMLCommonHandler fml, ITickHandler handler) {
        if (handler == null) return;
        Ticks164.registerClient125(handler, Side.CLIENT);
        Ticks164.registerClient125(handler, Side.SERVER);
    }

    // ---- 1.2.5's RenderBlocks read the size from the block at every call

    public static void renderBottomFace(RenderBlocks renderer, Block block, double x, double y, double z, int tile) {
        renderer.setRenderBoundsFromBlock(block);
        renderer.renderBottomFace(block, x, y, z, tile);
    }

    public static void renderTopFace(RenderBlocks renderer, Block block, double x, double y, double z, int tile) {
        renderer.setRenderBoundsFromBlock(block);
        renderer.renderTopFace(block, x, y, z, tile);
    }

    public static void renderEastFace(RenderBlocks renderer, Block block, double x, double y, double z, int tile) {
        renderer.setRenderBoundsFromBlock(block);
        renderer.renderEastFace(block, x, y, z, tile);
    }

    public static void renderWestFace(RenderBlocks renderer, Block block, double x, double y, double z, int tile) {
        renderer.setRenderBoundsFromBlock(block);
        renderer.renderWestFace(block, x, y, z, tile);
    }

    public static void renderNorthFace(RenderBlocks renderer, Block block, double x, double y, double z, int tile) {
        renderer.setRenderBoundsFromBlock(block);
        renderer.renderNorthFace(block, x, y, z, tile);
    }

    public static void renderSouthFace(RenderBlocks renderer, Block block, double x, double y, double z, int tile) {
        renderer.setRenderBoundsFromBlock(block);
        renderer.renderSouthFace(block, x, y, z, tile);
    }

    public static boolean renderStandardBlock(RenderBlocks renderer, Block block, int x, int y, int z) {
        renderer.setRenderBoundsFromBlock(block);
        return renderer.renderStandardBlock(block, x, y, z);
    }

    public static boolean renderStandardBlockWithAmbientOcclusion(RenderBlocks renderer, Block block, int x, int y, int z, float red, float green, float blue) {
        renderer.setRenderBoundsFromBlock(block);
        return renderer.renderStandardBlockWithAmbientOcclusion(block, x, y, z, red, green, blue);
    }

    public static boolean renderStandardBlockWithColorMultiplier(RenderBlocks renderer, Block block, int x, int y, int z, float red, float green, float blue) {
        renderer.setRenderBoundsFromBlock(block);
        return renderer.renderStandardBlockWithColorMultiplier(block, x, y, z, red, green, blue);
    }
}
