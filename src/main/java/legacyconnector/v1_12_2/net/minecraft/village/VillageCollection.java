package legacyconnector.v1_12_2.net.minecraft.village;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 village list of a world: the modern villages, found through their meeting points (bells) in the point-of-interest data. A
 * village asked for once keeps its object while its bell stands, and what the points of interest do not know of it is saved with the world.
 */
public class VillageCollection extends legacyconnector.v1_12_2.net.minecraft.world.storage.WorldSavedData {
    private World world;
    /** 1.12's village clock: counted by tick() and saved as "Tick" (mods read it by reflection for villages of their own worlds). */
    private int tickCounter;
    /** The villages asked for so far, by their bell. */
    private final java.util.Map<BlockPos, Village> mcc$known = new java.util.LinkedHashMap<>();

    /** The villages made of doors alone, the villagers' places whose doors are still to be looked at, and the doors found there. */
    private final List<Village> mcc$ofDoors = new ArrayList<>();
    private final List<BlockPos> villagerPositionsList = new ArrayList<>();
    private final List<VillageDoorInfo> newDoors = new ArrayList<>();

    public VillageCollection(String name) {
        super(name);
    }

    public VillageCollection(World world) {
        super(world == null ? "villages" : fileNameForProvider(World.mcc$get$provider(world)));
        this.world = world;
    }

    public void setWorldsForAll(World world) {
        this.world = world;
        mcc$known.values().forEach(village -> village.setWorld(world));
        mcc$ofDoors.forEach(village -> village.setWorld(world));
    }

    private Village mcc$village(BlockPos bell) {
        return mcc$known.computeIfAbsent(bell, at -> {
            Village village = Village.mcc$at(world, at);
            village.tick(tickCounter);
            return village;
        });
    }

    private net.minecraft.server.level.ServerLevel mcc$level() {
        return mcc$live(world);
    }

    /**
     * The level whose points of interest may be read: only on the server's thread and not while a chunk is made. The store loads and changes its
     * sections as it is asked, which no other thread may do.
     */
    static net.minecraft.server.level.ServerLevel mcc$live(World world) {
        return world != null && world.mcc$liveLevel() instanceof net.minecraft.server.level.ServerLevel s && s.getServer().isSameThread() ? s : null;
    }

    /**
     * Whether a server's world is asked where its villages are out of reach. There is none then, as for a village that is being built in 1.12.2,
     * which knew one only once villagers had lived in it. One small difference: for a later chunk of such a village 1.12.2 did find it.
     */
    private boolean mcc$outOfReach() {
        return world != null && world.mcc$levelObject() instanceof net.minecraft.server.level.ServerLevel && mcc$level() == null;
    }

    /** A mod's villager is here: the wooden doors around it are looked at on a later tick, one position a tick (at most 65 wait). */
    public void addToVillagerPositionList(BlockPos pos) {
        synchronized (villagerPositionsList) { // mods' structures may report from generation threads
            if (villagerPositionsList.size() <= 64 && !villagerPositionsList.contains(pos)) villagerPositionsList.add(new BlockPos(pos));
        }
    }

    private void dropOldestVillagerPosition() {
        BlockPos at;
        synchronized (villagerPositionsList) {
            if (villagerPositionsList.isEmpty()) return;
            at = villagerPositionsList.remove(0);
        }
        if (!world.isAreaLoaded(at, 16)) return;
        for (int x = -16; x < 16; ++x) {
            for (int y = -4; y < 4; ++y) {
                for (int z = -16; z < 16; ++z) {
                    BlockPos door = at.add(x, y, z);
                    if (!mcc$woodenDoor(world, door)) continue;
                    VillageDoorInfo known = checkDoorExistence(door);
                    if (known == null) addToNewDoorsList(door);
                    else known.setLastActivityTimestamp(tickCounter);
                }
            }
        }
    }

    private void addNewDoorsToVillageOrCreateVillage() {
        for (VillageDoorInfo door : newDoors) {
            Village village = getNearestVillage(door.getDoorBlockPos(), 32);
            if (village == null) {
                village = new Village(world);
                mcc$ofDoors.add(village);
                markDirty();
            }
            village.addVillageDoorInfo(door);
        }
        newDoors.clear();
    }

    private VillageDoorInfo checkDoorExistence(BlockPos pos) {
        for (VillageDoorInfo door : newDoors) {
            BlockPos at = door.getDoorBlockPos();
            if (at.getX() == pos.getX() && at.getZ() == pos.getZ() && Math.abs(at.getY() - pos.getY()) <= 1) return door;
        }
        for (Village village : mcc$ofDoors) {
            VillageDoorInfo door = village.getExistedDoor(pos);
            if (door != null) return door;
        }
        for (Village village : mcc$known.values()) {
            VillageDoorInfo door = village.getExistedDoor(pos);
            if (door != null) return door;
        }
        return null;
    }

    /** A door counts when more of the five blocks on one side of it see the sky than on the other; the side that sees less is the inside. */
    private void addToNewDoorsList(BlockPos door) {
        var ahead = legacyconnector.v1_12_2.net.minecraft.block.BlockDoor.getFacing(world, door);
        var behind = ahead.getOpposite();
        int open = countBlocksCanSeeSky(door, ahead, 5);
        int openBehind = countBlocksCanSeeSky(door, behind, open + 1);
        if (open != openBehind) newDoors.add(new VillageDoorInfo(door, open < openBehind ? ahead : behind, tickCounter));
    }

    private int countBlocksCanSeeSky(BlockPos from, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing side, int limit) {
        int seen = 0;
        for (int i = 1; i <= 5; ++i) if (world.canSeeSky(from.offset(side, i)) && ++seen >= limit) return seen;
        return seen;
    }

    /** A wooden door, the modern game's other woods too. */
    static boolean mcc$woodenDoor(World world, BlockPos pos) {
        var level = world.mcc$liveLevel();
        if (level != null) {
            var state = level.getBlockState(pos.mcc$modern());
            if (state.isAir()) return false;
            if (state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock) return state.is(net.minecraft.tags.BlockTags.WOODEN_DOORS);
        }
        var state = world.getBlockState(pos);
        return state.getBlock() instanceof legacyconnector.v1_12_2.net.minecraft.block.BlockDoor && state.getMaterial() == legacyconnector.v1_12_2.net.minecraft.block.material.Material.WOOD;
    }

    public void tick() {
        ++tickCounter;
        mcc$known.values().forEach(village -> village.tick(tickCounter));
        for (Village village : mcc$ofDoors) village.tick(tickCounter);
        if (mcc$ofDoors.removeIf(Village::isAnnihilated)) markDirty();
        if (world != null) {
            dropOldestVillagerPosition();
            addNewDoorsToVillageOrCreateVillage();
        }
        if (tickCounter % 400 != 0) return;
        var level = mcc$level();
        if (level != null) mcc$known.keySet().removeIf(bell -> level.isLoaded(bell.mcc$modern())
                && !level.getPoiManager().existsAtPosition(net.minecraft.world.entity.ai.village.poi.PoiTypes.MEETING, bell.mcc$modern()));
        markDirty();
    }

    public List<Village> getVillageList() {
        if (mcc$outOfReach()) return new ArrayList<>();
        List<Village> out = new ArrayList<>(mcc$ofDoors);
        var level = mcc$level();
        if (level == null) return out;
        for (var player : level.players()) {
            level.getPoiManager().findAll(h -> h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.MEETING), p -> true, player.blockPosition(), 128,
                    net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).forEach(p -> {
                        BlockPos center = BlockPos.mcc$of(p);
                        for (Village v : out) if (v.getCenter().equals(center)) return;
                        out.add(mcc$village(center));
                    });
        }
        return out;
    }

    /** Chunk sections with no bell far around: how far, and until when that is believed. Idle zombies ask every few ticks. */
    private record NoBell(int radius, long until) {}

    private final java.util.Map<Long, NoBell> mcc$noBells = new java.util.HashMap<>();

    /** Whether no bell is within the radius of any place in the position's chunk section; looked up again after five seconds. */
    private boolean mcc$noBellNear(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, int radius) {
        var section = net.minecraft.core.SectionPos.of(pos);
        long now = level.getGameTime();
        NoBell known = mcc$noBells.get(section.asLong());
        if (known != null && known.radius >= radius && now < known.until && known.until - now <= 100) return true;
        // the farthest corner of a section is 14 blocks from its middle
        if (level.getPoiManager().findClosest(h -> h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.MEETING), section.center(), radius + 14,
                net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).isPresent()) return false;
        if (mcc$noBells.size() > 1024) mcc$noBells.clear();
        mcc$noBells.put(section.asLong(), new NoBell(radius, now + 100));
        return true;
    }

    /** The village whose center is nearest {@code pos} within {@code radius} of its edge, or null. */
    public Village getNearestVillage(BlockPos pos, int radius) {
        if (pos == null || mcc$outOfReach()) return null;
        Village best = null;
        double nearest = Float.MAX_VALUE;
        for (Village village : mcc$ofDoors) {
            double distance = village.getCenter().distanceSq(pos);
            float reach = radius + village.getVillageRadius();
            if (distance < nearest && distance <= reach * reach) {
                best = village;
                nearest = distance;
            }
        }
        var level = mcc$level();
        if (level == null || mcc$noBellNear(level, pos.mcc$modern(), radius + 32)) return best;
        var found = level.getPoiManager().findClosest(h -> h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.MEETING), pos.mcc$modern(), radius + 32,
                net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY);
        return found.isPresent() && found.get().distSqr(pos.mcc$modern()) < nearest ? mcc$village(BlockPos.mcc$of(found.get())) : best;
    }

    @Override
    public void readFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        tickCounter = tag.getInteger("Tick");
        var villages = tag.getTagList("Villages", 10);
        for (int i = 0; i < villages.tagCount(); ++i) {
            Village village = new Village();
            village.readVillageDataFromNBT(villages.getCompoundTagAt(i));
            if (village.mcc$isBell()) mcc$known.put(village.getCenter(), village);
            else mcc$ofDoors.add(village);
        }
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound writeToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        tag.setInteger("Tick", tickCounter);
        var villages = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList();
        List<Village> all = new ArrayList<>(mcc$known.values());
        all.addAll(mcc$ofDoors);
        for (Village village : all) {
            if (!village.mcc$hasState()) continue;
            var saved = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound();
            village.writeVillageDataToNBT(saved);
            villages.appendTag(saved);
        }
        tag.setTag("Villages", villages);
        return tag;
    }

    public static String fileNameForProvider(legacyconnector.v1_12_2.net.minecraft.world.WorldProvider provider) {
        return "villages" + provider.getDimensionType().getSuffix();
    }
}
