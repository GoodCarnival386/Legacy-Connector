package legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.RegionRenderCacheBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 1.12.2 ChunkRenderWorker: takes chunk tasks from the {@link ChunkRenderDispatcher} and builds them. The game's own sections are built by the
 * modern section dispatcher; a worker here serves the tasks legacy code queues, or hands to {@link #processTask} itself.
 */
public class ChunkRenderWorker implements Runnable {
    private static final Logger LOGGER = LoggerFactory.getLogger("LegacyConnector/ChunkRender");
    private final ChunkRenderDispatcher chunkRenderDispatcher;
    /** The buffers this worker draws into; null: it borrows some from the dispatcher for each task. */
    private final RegionRenderCacheBuilder regionRenderCacheBuilder;
    private volatile boolean shouldRun = true;

    public ChunkRenderWorker(ChunkRenderDispatcher dispatcher) {
        this(dispatcher, null);
    }

    public ChunkRenderWorker(ChunkRenderDispatcher dispatcher, RegionRenderCacheBuilder builder) {
        this.chunkRenderDispatcher = dispatcher;
        this.regionRenderCacheBuilder = builder;
    }

    @Override
    public void run() {
        while (shouldRun) {
            try {
                processTask(chunkRenderDispatcher.getNextChunkUpdate());
            } catch (InterruptedException e) {
                LOGGER.debug("Stopping chunk worker due to interrupt");
                return;
            } catch (Throwable t) {
                // 1.12.2 ends the game with a crash report here; one failed task of a mod is logged instead
                LOGGER.error("Batching chunks", t);
                return;
            }
        }
    }

    protected void processTask(ChunkCompileTaskGenerator generator) throws InterruptedException {
        generator.getLock().lock();
        try {
            if (generator.getStatus() != ChunkCompileTaskGenerator.Status.PENDING) {
                if (!generator.isFinished()) LOGGER.warn("Chunk render task was {} when I expected it to be pending; ignoring task", generator.getStatus());
                return;
            }
            if (generator.getRenderChunk() == null) {
                generator.finish();
                return;
            }
            generator.setStatus(ChunkCompileTaskGenerator.Status.COMPILING);
        } finally {
            generator.getLock().unlock();
        }
        // the modern section fills its own buffers and uploads them itself: the task's buffers stay unused
        if (generator.getType() == ChunkCompileTaskGenerator.Type.REBUILD_CHUNK) chunkRenderDispatcher.updateChunkNow(generator.getRenderChunk());
        else chunkRenderDispatcher.mcc$resort(generator.getRenderChunk());
        generator.setStatus(ChunkCompileTaskGenerator.Status.DONE);
    }

    public void notifyToStop() {
        shouldRun = false;
    }
}
