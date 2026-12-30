package oldmod;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.DimensionType;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;

/** A mod's provider with a spawn point of its own. The first one to ask stays inside until {@link #goOn}. */
public class OwnSpawnProvider extends WorldProvider {
    public final CountDownLatch inside = new CountDownLatch(1), goOn = new CountDownLatch(1);
    private final AtomicBoolean first = new AtomicBoolean(true);

    public OwnSpawnProvider(World of) {
        world = of;
    }

    @Override
    public DimensionType getDimensionType() {
        return null;
    }

    @Override
    public BlockPos getSpawnPoint() {
        if (first.getAndSet(false)) {
            inside.countDown();
            try {
                if (!goOn.await(30, TimeUnit.SECONDS)) throw new IllegalStateException("nobody let it go on");
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
        return new BlockPos(9, 90, 9);
    }
}
