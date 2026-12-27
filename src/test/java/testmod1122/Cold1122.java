package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.BlockPane;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSnow;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;

/** A mod's layered snow and its window pane, both as the game made its own. */
public final class Cold1122 {
    private Cold1122() {}

    public static class Snow extends BlockSnow {}

    public static class Pane extends BlockPane {
        public Pane() {
            super(Material.GLASS, false);
        }
    }
}
