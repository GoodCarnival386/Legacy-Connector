package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.BlockAnvil;
import legacyconnector.v1_12_2.net.minecraft.block.BlockPistonMoving;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRedstoneComparator;

/** A mod's comparator, anvil and moving piston that leave the game's rules as they are. */
public final class OwnRedstone1122 {
    private OwnRedstone1122() {}

    public static class Comparator extends BlockRedstoneComparator {
        public Comparator() { super(false); }
    }

    public static class Anvil extends BlockAnvil {}

    public static class Moving extends BlockPistonMoving {}
}
