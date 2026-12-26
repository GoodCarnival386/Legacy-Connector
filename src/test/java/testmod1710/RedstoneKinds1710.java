package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneComparator;
import legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneRepeater;
import legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneWire;
import legacyconnector.v1_7_10.net.minecraft.block.BlockTripWire;

/** Blocks a 1.7.10 mod builds on the game's redstone parts, with nothing of their own. */
public final class RedstoneKinds1710 {
    private RedstoneKinds1710() {}

    public static class Repeater extends BlockRedstoneRepeater {
        public Repeater() { super(false); }
    }

    public static class Comparator extends BlockRedstoneComparator {
        public Comparator() { super(false); }
    }

    public static class Wire extends BlockRedstoneWire {}

    public static class Trip extends BlockTripWire {}
}
