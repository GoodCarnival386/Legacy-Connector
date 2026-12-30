package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A 1.16 mod's furnace, hopper or chest of its own type that leaves {@code tick()} to the game's class: the game's tile entity ticked itself then, today's
 * block hands a ticker to the game's own type only, so the furnace never burned.
 */
class GameTicks1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final BlockPos POS = new BlockPos(1, 2, 3);

    static class Furnace extends FurnaceBlockEntity {
        Furnace() {
            super(POS, Blocks.FURNACE.defaultBlockState());
        }
    }

    static class Own extends Furnace implements TickableBlockEntity1165 {
        int ticks;

        @Override
        public void tick() {
            ticks++;
        }
    }

    private static BlockEntityTicker<BlockEntity> ticker(BlockEntityTicker<BlockEntity> fromBlock, BlockEntity be, boolean client, boolean old) {
        return BlockEntity1165.tickerFor(fromBlock, be, client, b -> old);
    }

    @Test
    void anOldModsFurnaceGetsTheGamesTickOnTheServer() {
        assertNotNull(ticker(null, new Furnace(), false, true));
        assertNull(ticker(null, new Furnace(), true, true), "a furnace did nothing on the client");
        assertNull(ticker(null, new Furnace(), false, false), "a mod of a newer version answers for itself");
    }

    @Test
    void theBlocksOwnTickerStays() {
        BlockEntityTicker<BlockEntity> given = (level, pos, state, be) -> { };
        assertSame(given, ticker(given, new Furnace(), false, true));
    }

    @Test
    void anOwnTickIsStillTheOneThatRuns() {
        Own own = new Own();
        BlockEntityTicker<BlockEntity> ticker = ticker(null, own, false, true);
        assertNotSame(GameTicks1165.ticker(own, false), ticker);
        ticker.tick(null, POS, own.getBlockState(), own);
        assertEquals(1, own.ticks);
    }

    /** Which side each of the game's block entities worked on, and that a block entity that never ticked gets nothing. */
    @Test
    void theSides() {
        Map<Block, String> sides = Map.ofEntries(Map.entry(Blocks.BLAST_FURNACE, "server"), Map.entry(Blocks.HOPPER, "server"), Map.entry(Blocks.BREWING_STAND, "server"),
                Map.entry(Blocks.BEE_NEST, "server"), Map.entry(Blocks.TRAPPED_CHEST, "client"), Map.entry(Blocks.ENDER_CHEST, "client"),
                Map.entry(Blocks.ENCHANTING_TABLE, "client"), Map.entry(Blocks.CAMPFIRE, "both"), Map.entry(Blocks.SPAWNER, "both"), Map.entry(Blocks.BEACON, "both"),
                Map.entry(Blocks.BELL, "both"), Map.entry(Blocks.CONDUIT, "both"), Map.entry(Blocks.SHULKER_BOX, "both"), Map.entry(Blocks.END_GATEWAY, "both"),
                Map.entry(Blocks.BARREL, "none"), Map.entry(Blocks.DISPENSER, "none"));
        sides.forEach((block, side) -> {
            BlockEntity be = ((EntityBlock) block).newBlockEntity(POS, block.defaultBlockState());
            assertEquals(side.equals("server") || side.equals("both"), GameTicks1165.ticks(be, false), block + " on the server");
            assertEquals(side.equals("client") || side.equals("both"), GameTicks1165.ticks(be, true), block + " on the client");
        });
    }
}
