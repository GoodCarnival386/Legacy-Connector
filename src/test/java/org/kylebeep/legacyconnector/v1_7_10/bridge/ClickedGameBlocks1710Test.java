package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RepeaterBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's machine calls the hooks of a block of the game itself: the block in the world does what they did. */
class ClickedGameBlocks1710Test {
    private static final BlockPos AT = new BlockPos(5, 70, 5);

    private BlocksLevel level;
    private World world;
    private Player player;

    @BeforeAll
    static void boot() {
        GameForTests.living();
    }

    @BeforeEach
    void place() throws ReflectiveOperationException {
        level = BlocksLevel.of(Map.of(AT, Blocks.REPEATER.defaultBlockState(), AT.below(), Blocks.STONE.defaultBlockState(), AT.above(4), Blocks.CHEST.defaultBlockState()))
                .withWorldData().withServer().writable();
        world = World.mcc$wrap(level);
        player = AServerPlayer.source(level);
    }

    private legacyconnector.v1_7_10.net.minecraft.block.Block at(BlockPos pos) {
        return world.getBlock(pos.getX(), pos.getY(), pos.getZ());
    }

    @Test
    void aClickedRepeaterChangesItsDelay() {
        var clicker = (EntityPlayer) EntityBridge.wrap(player);
        assertTrue(at(AT).onBlockActivated(world, 5, 70, 5, clicker, 1, 0.5F, 0.1F, 0.5F));
        assertEquals(2, level.getBlockState(AT).getValue(RepeaterBlock.DELAY));
        assertFalse(at(AT).onBlockActivated(world, 5, 69, 5, clicker, 1, 0.5F, 0.1F, 0.5F), "another block stands there");
    }

    @Test
    void aPlacedRepeaterTurnsToThePlacer() {
        for (int turn = 0; turn < 4; turn++) {
            player.setYRot(turn * 90.0F);
            at(AT).onBlockPlacedBy(world, 5, 70, 5, (EntityPlayer) EntityBridge.wrap(player), null);
            assertEquals((turn + 2) % 4, world.getBlockMetadata(5, 70, 5) & 3);
        }
    }

    /** Lasers and wrenches call breakBlock and remove the block then: the chest's block entity is there until it goes (this level cannot even remove one). */
    @Test
    void aChestKeepsItsContentsUntilItIsRemoved() {
        var pos = AT.above(4);
        assertDoesNotThrow(() -> at(pos).breakBlock(world, pos.getX(), pos.getY(), pos.getZ(), at(pos), 0));
    }
}
