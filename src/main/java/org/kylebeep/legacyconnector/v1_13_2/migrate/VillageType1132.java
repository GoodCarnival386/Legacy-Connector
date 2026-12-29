package org.kylebeep.legacyconnector.v1_13_2.migrate;

/**
 * 1.13's {@code VillagePieces.Type}: what a village is built of. 1.14 replaced the villages by jigsaw pieces and names the pool they start from; the village
 * of the same biome takes the place of each kind.
 */
public enum VillageType1132 {
    OAK("plains"), SANDSTONE("desert"), ACACIA("savanna"), SPRUCE("taiga");

    private final String village;

    VillageType1132(String village) {
        this.village = village;
    }

    /** Its number in a saved village. */
    public int func_202604_a() {
        return ordinal();
    }

    /** The kind of a number, oak for one there is none of. */
    public static VillageType1132 func_202603_a(int number) {
        return number >= 0 && number < values().length ? values()[number] : OAK;
    }

    /** The pool 1.14's village of the kind starts from. */
    public static String pool(VillageType1132 type) {
        return "village/" + type.village + "/town_centers";
    }

    /** How far 1.14's villages grow; 1.13's number made its own villages larger and the game gave 0. */
    public static int depth(int size) {
        return 6;
    }
}
