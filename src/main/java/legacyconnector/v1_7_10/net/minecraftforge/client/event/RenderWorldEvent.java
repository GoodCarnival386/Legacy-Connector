package legacyconnector.v1_7_10.net.minecraftforge.client.event;

import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.WorldRenderer;
import legacyconnector.v1_7_10.net.minecraft.world.ChunkCache;

/**
 * Posted around each pass of a 16x16x16 section's rebuild. What a handler draws with the Tessellator becomes part of the section
 * ({@code SectionEvents1710}); GL state it sets for the section's own blocks is not kept, the modern renderer decides that.
 */
public abstract class RenderWorldEvent extends Event {
    public final WorldRenderer renderer;
    public final ChunkCache chunkCache;
    public final RenderBlocks renderBlocks;
    public final int pass;

    public RenderWorldEvent(WorldRenderer renderer, ChunkCache chunkCache, RenderBlocks renderBlocks, int pass) {
        this.renderer = renderer;
        this.chunkCache = chunkCache;
        this.renderBlocks = renderBlocks;
        this.pass = pass;
    }

    public static class Pre extends RenderWorldEvent {
        public Pre(WorldRenderer renderer, ChunkCache chunkCache, RenderBlocks renderBlocks, int pass) {
            super(renderer, chunkCache, renderBlocks, pass);
        }
    }

    public static class Post extends RenderWorldEvent {
        public Post(WorldRenderer renderer, ChunkCache chunkCache, RenderBlocks renderBlocks, int pass) {
            super(renderer, chunkCache, renderBlocks, pass);
        }
    }
}
