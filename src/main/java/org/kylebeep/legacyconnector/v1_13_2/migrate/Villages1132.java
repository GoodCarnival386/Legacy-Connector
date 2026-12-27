package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.VillageSiege;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.Level;

/** 1.13's {@code VillageCollection} of a level ({@link Village1132}), and the level's siege, one of its spawners since 1.16. */
public class Villages1132 {
    private static final Map<Level, Villages1132> OF = new WeakHashMap<>();

    private final java.lang.ref.WeakReference<ServerLevel> level;
    private final Map<BlockPos, Village1132> known = new HashMap<>();

    private Villages1132(ServerLevel level) {
        this.level = new java.lang.ref.WeakReference<>(level);
    }

    /** {@code world.getVillageCollection()}: null on a client, as in 1.13. */
    public static Villages1132 of(Level level) {
        if (!(level instanceof ServerLevel server)) return null;
        synchronized (OF) {
            return OF.computeIfAbsent(server, key -> new Villages1132(server));
        }
    }

    private List<Village1132> around(ServerLevel here, BlockPos pos, int range) {
        return here.getPoiManager().getInRange(type -> type.is(PoiTypes.MEETING), pos, range, PoiManager.Occupancy.ANY)
                .map(point -> known.computeIfAbsent(point.getPos().immutable(), at -> new Village1132(here, at))).toList();
    }

    /** {@code getNearestVillage(pos, radius)}: the nearest one whose own radius and the given one reach the position. */
    public Village1132 func_176056_a(BlockPos pos, int radius) {
        ServerLevel here = level.get();
        if (here == null) return null;
        Village1132 nearest = null;
        double best = Float.MAX_VALUE;
        for (Village1132 village : around(here, pos, radius + Village1132.RADIUS)) {
            double distance = village.func_180608_a().distSqr(pos);
            float reach = radius + village.func_75568_b();
            if (distance >= best || distance > reach * reach) continue;
            nearest = village;
            best = distance;
        }
        return nearest == null ? null : nearest.counted();
    }

    /** {@code getVillageList()}: the villages found so far that still have their bell, and those near a player. */
    public List<Village1132> func_75540_b() {
        ServerLevel here = level.get();
        if (here == null) return new ArrayList<>();
        known.keySet().removeIf(at -> here.isLoaded(at) && !here.getPoiManager().existsAtPosition(PoiTypes.MEETING, at));
        here.players().forEach(player -> around(here, player.blockPosition(), 2 * Village1132.RADIUS));
        List<Village1132> out = new ArrayList<>(known.values());
        out.forEach(Village1132::counted);
        return out;
    }

    // ------------------------------------------------------------------ world.villageSiege

    public static VillageSiege siege(ServerLevel level) {
        for (CustomSpawner spawner : level.customSpawners) if (spawner instanceof VillageSiege siege) return siege;
        return null;
    }

    /** A mod's own siege takes the place of the game's. */
    public static void setSiege(ServerLevel level, VillageSiege siege) {
        List<CustomSpawner> spawners = new ArrayList<>(level.customSpawners);
        spawners.removeIf(VillageSiege.class::isInstance);
        if (siege != null) spawners.add(siege);
        level.customSpawners = List.copyOf(spawners);
    }

    /** What 1.13's {@code siege.tick()} did not tell: how many mobs came (the game does not read it). */
    public static int spawned(ServerLevel level) {
        return 0;
    }
}
