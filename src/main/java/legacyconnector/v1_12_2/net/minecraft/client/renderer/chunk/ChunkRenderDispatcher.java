package legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.PriorityBlockingQueue;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RegionRenderCacheBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.kylebeep.legacyconnector.v1_12_2.client.Fields1122;

/**
 * 1.12.2 ChunkRenderDispatcher ({@code RenderGlobal.renderDispatcher}): builds and uploads chunks. The modern section dispatcher of the level
 * renderer does the work and is looked up at each call (it is made anew with the renderer). No 1.12.2 worker threads run, so
 * {@link #listThreadedWorkers} is empty, the state 1.12.2 has on a one-processor machine: tasks legacy code puts into
 * {@link #queueChunkUpdates} are then done by {@link #runChunkUploads} on the render thread.
 */
public class ChunkRenderDispatcher {
    private final List<ChunkRenderWorker> listThreadedWorkers = new ArrayList<>();
    /** Not final: legacy code replaces it with a queue of its own. */
    private PriorityBlockingQueue<ChunkCompileTaskGenerator> queueChunkUpdates = new PriorityBlockingQueue<>();
    private final ChunkRenderWorker renderWorker;

    public ChunkRenderDispatcher() {
        this(-1);
    }

    /** @param countRenderBuilders Forge's number of build buffers; the modern dispatcher sizes its own pool */
    public ChunkRenderDispatcher(int countRenderBuilders) {
        this.renderWorker = new ChunkRenderWorker(this, new RegionRenderCacheBuilder());
    }

    private static SectionRenderDispatcher modern() {
        Minecraft mc = Minecraft.getInstance();
        return mc == null || mc.levelRenderer == null ? null : mc.levelRenderer.getSectionRenderDispatcher();
    }

    @SuppressWarnings("unchecked")
    private static Runnable nextUpload() {
        SectionRenderDispatcher d = modern();
        var uploads = d == null ? null : (Queue<Runnable>) Fields1122.get(SectionRenderDispatcher.class, d, "toUpload");
        return uploads == null ? null : uploads.poll();
    }

    public String getDebugInfo() {
        SectionRenderDispatcher d = modern();
        return d == null ? "pC: 000, single-threaded" : d.getStats();
    }

    /** Runs waiting builds and uploads until none is left or the time is over (0: one round); true when an upload ran. */
    public boolean runChunkUploads(long finishTimeNano) {
        boolean uploaded = false;
        boolean worked;
        do {
            worked = false;
            if (listThreadedWorkers.isEmpty()) {
                ChunkCompileTaskGenerator task = queueChunkUpdates.poll();
                if (task != null) {
                    try {
                        renderWorker.processTask(task);
                        worked = true;
                    } catch (InterruptedException e) {
                        org.slf4j.LoggerFactory.getLogger("LegacyConnector/ChunkRender").warn("Skipped task due to interrupt");
                    }
                }
            }
            Runnable upload = nextUpload();
            if (upload != null) {
                upload.run();
                worked = true;
                uploaded = true;
            }
        } while (finishTimeNano != 0L && worked && finishTimeNano >= System.nanoTime());
        return uploaded;
    }

    /** Queues a rebuild with the modern dispatcher; true as in 1.12.2 when the task was taken. */
    public boolean updateChunkLater(RenderChunk chunkRenderer) {
        var section = chunkRenderer.mcc$section();
        SectionRenderDispatcher d = modern();
        if (section == null || d == null) return updateChunkNow(chunkRenderer);
        section.rebuildSectionAsync(d, new RenderRegionCache());
        return true;
    }

    /** Builds the chunk before returning. Off the render thread it is queued instead: the modern build uploads at once, which needs the GL context. */
    public boolean updateChunkNow(RenderChunk chunkRenderer) {
        var section = chunkRenderer.mcc$section();
        SectionRenderDispatcher d = modern();
        if (section == null || d == null) {
            chunkRenderer.mcc$takenForCompile(); // a chunk a mod made itself is compiled when it is drawn
            return true;
        }
        if (com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) d.rebuildSectionSync(section, new RenderRegionCache());
        else section.rebuildSectionAsync(d, new RenderRegionCache());
        return true;
    }

    public boolean updateTransparencyLater(RenderChunk chunkRenderer) {
        return mcc$resort(chunkRenderer);
    }

    boolean mcc$resort(RenderChunk chunk) {
        var section = chunk.mcc$section();
        SectionRenderDispatcher d = modern();
        return section == null || d == null || section.resortTransparency(RenderType.translucent(), d);
    }

    /** Finishes the waiting tasks legacy code queued. (The modern dispatcher's own are dropped by the level renderer.) */
    public void clearChunkUpdates() {
        for (ChunkCompileTaskGenerator task; (task = queueChunkUpdates.poll()) != null; ) task.finish();
    }

    public void stopChunkUpdates() {
        clearChunkUpdates();
        while (runChunkUploads(0L)) {
        }
    }

    public boolean hasNoChunkUpdates() {
        SectionRenderDispatcher d = modern();
        return queueChunkUpdates.isEmpty() && (d == null || d.isQueueEmpty());
    }

    public boolean hasNoFreeRenderBuilders() {
        SectionRenderDispatcher d = modern();
        return d != null && d.getFreeBufferCount() == 0;
    }

    /** The buffers are not pooled here (see {@link #allocateRenderBuilder}). */
    public void freeRenderBuilder(RegionRenderCacheBuilder builder) {
    }

    public RegionRenderCacheBuilder allocateRenderBuilder() throws InterruptedException {
        return new RegionRenderCacheBuilder();
    }

    public ChunkCompileTaskGenerator getNextChunkUpdate() throws InterruptedException {
        return queueChunkUpdates.take();
    }

    public void stopWorkerThreads() {
        clearChunkUpdates();
        for (ChunkRenderWorker worker : listThreadedWorkers) worker.notifyToStop();
        listThreadedWorkers.clear();
    }
}
