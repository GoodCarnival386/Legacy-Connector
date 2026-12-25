package legacyconnector.v1_12_2.net.minecraft.world;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;

/**
 * Places an entity arriving in a world. Vanilla's nether portal search is the modern game's own (it runs for vanilla travel);
 * this base keeps the entity where it arrives, and mods' subclasses place it themselves.
 */
public class Teleporter implements legacyconnector.v1_12_2.net.minecraftforge.common.util.ITeleporter {
    protected final WorldServer world;
    protected final Random random;
    /** Portals found recently, by packed chunk-column position (mods' teleporters cache their own portals here). */
    protected final it.unimi.dsi.fastutil.longs.Long2ObjectMap<PortalPosition> destinationCoordinateCache = new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>(4096);

    public Teleporter(WorldServer worldIn) {
        this.world = worldIn;
        this.random = new Random(worldIn.getSeed());
    }

    public void placeInPortal(Entity entityIn, float rotationYaw) {
        if (world != null && world.mcc$level() instanceof net.minecraft.server.level.ServerLevel end && end.dimension() == net.minecraft.world.level.Level.END) {
            // no portal search in the End: its platform is built under who has just arrived at the entrance
            var place = world.getSpawnCoordinate();
            if (place != null && entityIn != null && entityIn.mcc$modern() != null) {
                org.kylebeep.legacyconnector.core.LegacyTravel.onEndPlatform(end, entityIn.mcc$modern(), place.mcc$modern());
            }
            return;
        }
        if (!placeInExistingPortal(entityIn, rotationYaw)) {
            makePortal(entityIn);
            placeInExistingPortal(entityIn, rotationYaw);
        }
    }

    public boolean placeInExistingPortal(Entity entityIn, float rotationYaw) {
        return true;
    }

    public boolean makePortal(Entity entityIn) {
        return false;
    }

    /** Every 100 ticks forgets cached portals not used in the last 300 ticks. */
    public void removeStalePortalLocations(long worldTime) {
        if (worldTime % 100L != 0L) return;
        long oldest = worldTime - 300L;
        destinationCoordinateCache.values().removeIf(p -> p == null || p.lastUpdateTime < oldest);
    }

    /** A cached portal position and when it was last used. */
    public class PortalPosition extends legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos {
        public long lastUpdateTime;

        public PortalPosition(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, long lastUpdate) {
            super(pos.getX(), pos.getY(), pos.getZ());
            this.lastUpdateTime = lastUpdate;
        }
    }

    /**
     * Loads the chunk a traveller stands in once a teleporter has placed it: all 1.12.2 loaded itself ({@code preparePlayer} for a player, {@code spawnEntity}
     * for another entity). Before the teleporter ran it loaded nothing, the teleporter's own reads did ({@link #mcc$place}).
     */
    public static void mcc$loadDestination(net.minecraft.world.level.Level level, double x, double z) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel sl) || !sl.getServer().isSameThread()) return;
        try {
            sl.getChunk(net.minecraft.util.Mth.floor(x) >> 4, net.minecraft.util.Mth.floor(z) >> 4);
        } catch (RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Entities").debug("Could not load the destination chunk of a teleport", e);
        }
    }

    /**
     * Lets a teleporter place an arrived traveller: what it reads around the arrival is loaded, as far as 1.12's portal search looked (128 blocks), and only
     * that. A 5x5 load ahead of it made the player wait for land the teleporter never looked at, or looked at after moving the arrival elsewhere.
     */
    public static void mcc$place(legacyconnector.v1_12_2.net.minecraftforge.common.util.ITeleporter teleporter, World world, Entity entity, float yaw) {
        org.kylebeep.legacyconnector.core.worldgen.LegacySearches.action(org.kylebeep.legacyconnector.core.worldgen.LegacySearches.Action.ARRIVAL,
                () -> teleporter.placeEntity(world, entity, yaw));
        var placed = entity == null ? null : entity.mcc$modern();
        if (placed != null) mcc$loadDestination(placed.level(), placed.getX(), placed.getZ());
    }

    /** Forge's ITeleporter hook. */
    @Override
    public void placeEntity(World world, Entity entity, float yaw) {
        placeInPortal(entity, yaw);
    }

    @Override
    public boolean isVanilla() {
        return getClass() == Teleporter.class;
    }
}
