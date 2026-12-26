package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge's default removal told the block of the break; NeoForge's game mode does, and its default removal does not. */
class BlockBreaks1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final List<String> HEARD = new ArrayList<>();

    /** Drops its contents when told. */
    static class Crate extends Block {
        Crate() {
            super(Properties.of());
        }

        @Override
        public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            HEARD.add("told");
            return state;
        }
    }

    /** As a translated mod's block whose removal calls {@code super}. */
    static class Vault extends Crate {
        @Override
        public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
            HEARD.add("removal");
            return BlockBreaks1201.removedDefault(this, state, level, pos, player, willHarvest, fluid);
        }
    }

    @Test
    void aBlockIsToldOnceHoweverItGoes() throws Exception {
        var at = new BlockPos(3, 64, 3);
        var state = Blocks.STONE.defaultBlockState();
        var level = BlocksLevel.of(Map.of(at, state)).withWorldData().withServer().writable();

        HEARD.clear();
        assertTrue(BlockBreaks1201.removedDefault(Allocated.of(Vault.class), state, level, at, null, true, Fluids.EMPTY.defaultFluidState()));
        assertEquals(List.of("told"), HEARD);
        assertTrue(level.getBlockState(at).isAir());

        // a mod's hammer takes away a block without a removal of its own
        level.put(at, state);
        HEARD.clear();
        assertTrue(BlockBreaks1201.removed(Allocated.of(Crate.class), state, level, at, null, true, Fluids.EMPTY.defaultFluidState()));
        assertEquals(List.of("told"), HEARD);
        assertTrue(level.getBlockState(at).isAir());
    }

    @Test
    void onlyATranslatedModsOwnRemovalTellsTheBlock() {
        assertTrue(BlockBreaks1201.ownRemoval(Vault.class, c -> true));
        assertFalse(BlockBreaks1201.ownRemoval(Vault.class, c -> false), "a native mod's block is told by the game");
        assertFalse(BlockBreaks1201.ownRemoval(Crate.class, c -> true));
        assertFalse(BlockBreaks1201.ownRemoval(Blocks.CHEST.getClass(), c -> true));
    }
}
