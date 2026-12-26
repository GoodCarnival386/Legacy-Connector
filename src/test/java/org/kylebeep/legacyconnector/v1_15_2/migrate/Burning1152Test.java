package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** Which blocks burn who stands in them: only a marked one, by its own answer at its place. */
class Burning1152Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** Burns above 10. */
    static class Embers extends Block implements Fire1152.BurningBlock {
        Embers() {
            super(BlockBehaviour.Properties.of());
        }

        @Override
        public boolean isBurning(BlockState state, BlockGetter level, BlockPos pos) {
            if (pos.getY() == 0) throw new IllegalStateException("a mod's failure");
            return pos.getY() > 10;
        }
    }

    @Test
    void onlyAMarkedBlockBurnsByItsAnswer() throws Exception {
        var embers = Allocated.of(Embers.class); // no block is made after the registries froze
        assertTrue(Fire1152.burns(embers, null, EmptyBlockGetter.INSTANCE, new BlockPos(0, 50, 0)));
        assertFalse(Fire1152.burns(embers, null, EmptyBlockGetter.INSTANCE, new BlockPos(0, 5, 0)));
        assertFalse(Fire1152.burns(embers, null, EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        assertFalse(Fire1152.burns(Blocks.FIRE, Blocks.FIRE.defaultBlockState(), EmptyBlockGetter.INSTANCE, new BlockPos(0, 50, 0)));
    }
}
