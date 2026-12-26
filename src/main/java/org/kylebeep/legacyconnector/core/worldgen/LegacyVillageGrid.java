package org.kylebeep.legacyconnector.core.worldgen;

import com.google.gson.JsonObject;

/**
 * How far apart a legacy mod set the overworld's villages: in chunks, one village per cell of {@code distance}, at least {@code separation} from the next
 * cell's (the fields of the old {@code MapGenVillage} a mod writes when Forge shows it the generator, {@code InitMapGenEvent}). The modern game places
 * villages by the same two numbers, so its own village set takes them.
 */
public record LegacyVillageGrid(int distance, int separation) {
    /** The old game's own; a generator with these says nothing, and the modern game keeps its spacing. */
    private static final int DISTANCE = 32, SEPARATION = 8;

    /** The grid a mod set, or null for the old game's own or one no village fits. */
    public static LegacyVillageGrid of(int distance, int separation) {
        if (distance < 1 || distance == DISTANCE && separation == SEPARATION) return null;
        return new LegacyVillageGrid(distance, Math.max(0, Math.min(separation, distance - 1)));
    }

    /** What the mods of both old versions with such an event asked for (the newer one's first); null when none did. */
    public static LegacyVillageGrid asked() {
        LegacyVillageGrid grid = org.kylebeep.legacyconnector.v1_12_2.bridge.MapGenStructures1122.villageGrid();
        return grid != null ? grid : org.kylebeep.legacyconnector.v1_7_10.bridge.MapGenStructures1710.villageGrid();
    }

    /** As a structure set's placement names them. */
    public JsonObject json() {
        JsonObject o = new JsonObject();
        o.addProperty("spacing", distance);
        o.addProperty("separation", separation);
        return o;
    }
}
