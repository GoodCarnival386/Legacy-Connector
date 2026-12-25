package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.block.BlockDeadBush;
import legacyconnector.v1_7_10.net.minecraft.block.BlockEnchantmentTable;
import legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneWire;
import legacyconnector.v1_7_10.net.minecraft.block.BlockTallGrass;

/** A mod's blocks built on vanilla ones that are lower than a block. */
public final class LowKinds1710 {
    private LowKinds1710() {}

    public static class Grass extends BlockTallGrass {}

    public static class Bush extends BlockDeadBush {}

    public static class Wire extends BlockRedstoneWire {}

    public static class Table extends BlockEnchantmentTable {}
}
