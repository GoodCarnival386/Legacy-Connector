package legacyconnector.v1_12_2.net.minecraft.village;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 village, mapped onto the modern village structure of points of interest: its center is a meeting point (village bell), its
 * doors are the beds (homes) around it, its villagers and iron golems the ones within its radius. Player reputation is kept here.
 */
public class Village {
    @Deprecated
    public World world;
    private World mcc$world;
    private BlockPos center = BlockPos.ORIGIN;
    private int villageRadius = 32;
    @Deprecated
    public int numIronGolems;
    private final Map<String, Integer> playerReputation = new java.util.concurrent.ConcurrentHashMap<>();
    private int tickCounter;

    public Village() {
    }

    public Village(World world) {
        this.mcc$world = world;
    }

    public static Village mcc$at(World world, BlockPos center) {
        Village v = new Village(world);
        v.center = center;
        return v;
    }

    public static World mcc$get$world(Village v) {
        return v.mcc$world;
    }

    public static void mcc$set$world(Village v, World w) {
        v.mcc$world = w;
    }

    public static int mcc$get$numIronGolems(Village v) {
        return v.mcc$count(net.minecraft.world.entity.animal.IronGolem.class, legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityIronGolem.class);
    }

    public static void mcc$set$numIronGolems(Village v, int n) {
    }

    public void setWorld(World world) {
        this.mcc$world = world;
    }

    private net.minecraft.server.level.ServerLevel mcc$level() {
        return mcc$world != null && mcc$world.mcc$level() instanceof net.minecraft.server.level.ServerLevel s ? s : null;
    }

    /** The game's own of a kind and the mods' that extend it. */
    private int mcc$count(Class<? extends net.minecraft.world.entity.Entity> type, Class<? extends legacyconnector.v1_12_2.net.minecraft.entity.Entity> legacy) {
        var level = mcc$level();
        if (level == null) return 0;
        var c = center.mcc$modern();
        var box = new net.minecraft.world.phys.AABB(c).inflate(villageRadius, 4.0D, villageRadius);
        return level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, box, e -> type.isInstance(e)
                || e instanceof org.kylebeep.legacyconnector.v1_12_2.entity.Host1122 host && legacy.isInstance(host.mcc$legacy())).size();
    }

    private int mcc$looked = Integer.MIN_VALUE;

    /** Every second at most: a village without villagers forgets what it thought of the players. */
    void mcc$look() {
        int now = mcc$now();
        if (mcc$level() == null || mcc$looked != Integer.MIN_VALUE && Math.abs(now - mcc$looked) < 20) return;
        mcc$looked = now;
        if (!playerReputation.isEmpty() && getNumVillagers() == 0) playerReputation.clear();
    }

    /** The village's clock: the world's, as nothing ticks the villages. */
    private int mcc$now() {
        var level = mcc$level();
        return level == null ? tickCounter : (int) level.getGameTime();
    }

    private List<net.minecraft.core.BlockPos> mcc$homes() {
        var level = mcc$level();
        if (level == null) return List.of();
        return level.getPoiManager().findAll(h -> h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME), p -> true, center.mcc$modern(),
                villageRadius, net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).toList();
    }

    public void tick(int tickCounter) {
        this.tickCounter = tickCounter;
    }

    public BlockPos getCenter() {
        return center;
    }

    public int getVillageRadius() {
        return villageRadius;
    }

    public int getNumVillageDoors() {
        return mcc$homes().size();
    }

    public int getTicksSinceLastDoorAdding() {
        return 0;
    }

    public int getNumVillagers() {
        return mcc$count(net.minecraft.world.entity.npc.Villager.class, legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityVillager.class);
    }

    public boolean isBlockPosWithinSqVillageRadius(BlockPos pos) {
        return center.distanceSq(pos) < (double) (villageRadius * villageRadius);
    }

    public List<VillageDoorInfo> getVillageDoorInfoList() {
        List<VillageDoorInfo> out = new ArrayList<>();
        for (var p : mcc$homes()) out.add(new VillageDoorInfo(BlockPos.mcc$of(p), legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.NORTH, tickCounter));
        return out;
    }

    public VillageDoorInfo getNearestDoor(BlockPos pos) {
        VillageDoorInfo best = null;
        int bestDist = Integer.MAX_VALUE;
        for (VillageDoorInfo d : getVillageDoorInfoList()) {
            int dist = d.getDistanceToDoorBlockSq(pos);
            if (dist < bestDist) {
                best = d;
                bestDist = dist;
            }
        }
        return best;
    }

    public VillageDoorInfo getDoorInfo(BlockPos pos) {
        return getNearestDoor(pos);
    }

    public VillageDoorInfo getExistedDoor(BlockPos pos) {
        if (center.distanceSq(pos) > (double) (villageRadius * villageRadius)) return null;
        for (VillageDoorInfo d : getVillageDoorInfoList()) {
            if (d.getDoorBlockPos().getX() == pos.getX() && d.getDoorBlockPos().getZ() == pos.getZ() && Math.abs(d.getDoorBlockPos().getY() - pos.getY()) <= 1) return d;
        }
        return null;
    }

    /** A random spot in the village where an entity of that size fits (1.12: ten tries). */
    public legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d findRandomSpawnPos(BlockPos pos, int x, int y, int z) {
        var level = mcc$level();
        java.util.Random rand = new java.util.Random();
        for (int i = 0; i < 10; ++i) {
            BlockPos p = pos.add(rand.nextInt(16) - 8, rand.nextInt(6) - 3, rand.nextInt(16) - 8);
            if (isBlockPosWithinSqVillageRadius(p) && level != null && level.noCollision(new net.minecraft.world.phys.AABB(p.getX(), p.getY(), p.getZ(),
                    p.getX() + x, p.getY() + y, p.getZ() + z)) && level.getBlockState(p.mcc$modern().below()).isSolid()) {
                return new legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d(p.getX(), p.getY(), p.getZ());
            }
        }
        return null;
    }

    /** Entities that attacked the village or its villagers and when (game time); they are forgotten after 300 ticks (1.12). */
    private final java.util.List<Object[]> mcc$aggressors = new java.util.ArrayList<>();

    /** The aggressor of the village nearest to the defender (1.12: the village's recorded attackers that are still alive and recent), or null. */
    public legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase findNearestVillageAggressor(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase defender) {
        var level = mcc$level();
        long now = level == null ? 0L : level.getGameTime();
        double best = Double.MAX_VALUE;
        legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase found = null;
        var it = mcc$aggressors.iterator();
        while (it.hasNext()) {
            var rec = it.next();
            var who = (legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase) rec[0];
            if (now - (Long) rec[1] > 300L || !who.isEntityAlive()) {
                it.remove();
                continue;
            }
            double d = who.getDistanceSq(defender);
            if (d <= best) {
                found = who;
                best = d;
            }
        }
        return found;
    }

    /** The nearest player whose reputation in the village is low enough to be attacked on sight by the village's defender, or null. */
    public legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer getNearestTargetPlayer(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase defender) {
        World w = mcc$world;
        if (w == null || defender == null) return null;
        double best = Double.MAX_VALUE;
        legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer found = null;
        for (var p : World.mcc$get$playerEntities(w)) {
            if (p == null || !isPlayerReputationTooLow(p.getName()) && !isPlayerReputationTooLow(p.getUniqueID())) continue;
            double d = p.getDistanceSq(defender);
            if (d <= best) {
                found = p;
                best = d;
            }
        }
        return found;
    }

    public boolean isPlayerReputationTooLow(java.util.UUID id) {
        return getPlayerReputation(id) <= -15;
    }

    public void addOrRenewAgressor(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase entity) {
        var m = entity == null ? null : entity.mcc$entity;
        var level = mcc$level();
        if (entity != null && level != null) {
            mcc$aggressors.removeIf(rec -> rec[0] == entity);
            mcc$aggressors.add(new Object[] {entity, level.getGameTime()});
        }
        if (m instanceof net.minecraft.world.entity.LivingEntity l && level != null) {
            var c = center.mcc$modern();
            for (var golem : level.getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, new net.minecraft.world.phys.AABB(c).inflate(villageRadius))) {
                if (golem.getTarget() == null) golem.setTarget(l);
            }
        }
    }

    /** 1.12.2 kept the reputation by the player's id; the forms with a name look that up. */
    private String mcc$key(String name) {
        var level = mcc$level();
        var server = level == null ? null : level.getServer();
        if (server == null || name == null) return name;
        var player = server.getPlayerList().getPlayerByName(name);
        if (player != null) return player.getStringUUID();
        var cache = server.getProfileCache();
        return cache == null ? name : cache.get(name).map(p -> p.getId().toString()).orElse(name);
    }

    public int getPlayerReputation(String name) {
        return mcc$reputation(mcc$key(name));
    }

    private int mcc$reputation(String key) {
        Integer r = playerReputation.get(key);
        return r == null ? 0 : r;
    }

    public int getPlayerReputation(java.util.UUID id) {
        return mcc$reputation(id == null ? "" : id.toString());
    }

    public int modifyPlayerReputation(String name, int amount) {
        return mcc$modifyReputation(mcc$key(name), amount);
    }

    private int mcc$modifyReputation(String key, int amount) {
        int r = net.minecraft.util.Mth.clamp(mcc$reputation(key) + amount, -30, 10);
        playerReputation.put(key, r);
        return r;
    }

    public int modifyPlayerReputation(java.util.UUID id, int amount) {
        return mcc$modifyReputation(id == null ? "" : id.toString(), amount);
    }

    public boolean isPlayerReputationTooLow(String name) {
        return getPlayerReputation(name) <= -15;
    }

    public void setDefaultPlayerReputation(int reputation) {
        for (String key : playerReputation.keySet()) mcc$modifyReputation(key, reputation);
    }

    /** When its mating season ended (0: never); it begins again after three minutes. */
    private int noBreedTicks;

    public boolean isMatingSeason() {
        return noBreedTicks == 0 || mcc$now() - noBreedTicks >= 3600;
    }

    public void endMatingSeason() {
        noBreedTicks = mcc$now();
    }

    public boolean isAnnihilated() {
        return getNumVillageDoors() == 0;
    }

    public <T> T getCapability(legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.Capability<T> capability,
            legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing) {
        return null;
    }

    public boolean hasCapability(legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.Capability<?> capability,
            legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing) {
        return false;
    }
}
