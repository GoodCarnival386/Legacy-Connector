package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacySensitivity;

/**
 * Forward stage C (1.19.2 -> 1.20.1): the block constructors 1.19.3 gave a {@link BlockSetType} or {@link WoodType} (sounds, who may open the
 * block, how long a button stays pressed). A 1.19.2 mod named none, so each takes what its 1.19.2 vanilla counterpart did: wooden behaviour for
 * doors, trapdoors and fence gates (an iron-like mod door therefore opens by hand), the old sensitive flag or sensitivity for buttons and plates.
 * Rows: forward/1.19.2/mc-calls.tsv (stage 1, blocks).
 */
public final class Blocks1192 {
    private Blocks1192() {}

    /** The wooden set for a block whose 1.19.2 constructor took only its properties. */
    /** 1.19.2 {@code StandingAndWallBlockItem(Block, Block, Properties)}: the wall block hung on the sides, the attach direction 1.19.3 added is DOWN. */
    public static net.minecraft.core.Direction standingAttach(net.minecraft.world.item.Item.Properties properties) {
        return net.minecraft.core.Direction.DOWN;
    }

    public static BlockSetType oakSet(BlockBehaviour.Properties properties) {
        return BlockSetType.OAK;
    }

    /** {@code FenceGateBlock(Properties)}: the oak wood type (sounds of the 1.19.2 gate). */
    public static WoodType oakWood(BlockBehaviour.Properties properties) {
        return WoodType.OAK;
    }

    /** {@code ButtonBlock(boolean sensitive, Properties)}: a sensitive (arrow-pressable) button was the wooden one. */
    public static BlockSetType buttonSet(boolean sensitive) {
        return sensitive ? BlockSetType.OAK : BlockSetType.STONE;
    }

    /** How long the 1.19.2 button stayed pressed: 30 ticks for wood, 20 for stone. */
    public static int buttonTicks(boolean sensitive) {
        return sensitive ? 30 : 20;
    }

    /** {@code PressurePlateBlock(Sensitivity, Properties)}: wooden plates reacted to every entity, stone plates to mobs. */
    public static BlockSetType plateSet(LegacySensitivity sensitivity) {
        return sensitivity == LegacySensitivity.MOBS ? BlockSetType.STONE : BlockSetType.OAK;
    }

    /** {@code WoodType.create(String)}: a wood type with the oak block set (1.19.3 added the set; the caller registers it as before). */
    public static WoodType createWoodType(String name) {
        return new WoodType(name, BlockSetType.OAK);
    }
}
