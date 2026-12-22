package legacyconnector.v1_12_2.net.minecraft.util;

public enum BlockRenderLayer {
    SOLID("Solid"), CUTOUT_MIPPED("Mipped Cutout"), CUTOUT("Cutout"), TRANSLUCENT("Translucent");

    private final String layerName;

    /** The compiler's own array of the constants, which mods' class patches read by its name. */
    public static BlockRenderLayer[] mcc$get$$VALUES() {
        return values();
    }

    BlockRenderLayer(String layerName) {
        this.layerName = layerName;
    }

    @Override
    public String toString() {
        return layerName;
    }
}
