package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * 1.20.1's {@code FallingBlock} was concrete: mods built plain falling blocks with {@code new FallingBlock(properties)} (Ad Astra's moon sand, Chipped's
 * gravels, Stargate Journey's sulfur sand). 1.21.1 made it abstract (its block codec), so that construction threw {@code InstantiationError} and the block
 * became a stand-in. The construction is redirected here (mc-calls {@code FallingBlock.<init>}); it is still a {@code FallingBlock} for every check, and it
 * falls, ticks and shows its dust as vanilla's does. Mod subclasses keep extending {@code FallingBlock} itself.
 */
public class LegacyFallingBlock extends FallingBlock {
    public static final MapCodec<LegacyFallingBlock> CODEC = simpleCodec(LegacyFallingBlock::new);

    public LegacyFallingBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends FallingBlock> codec() {
        return CODEC;
    }

    /** {@code new FallingBlock(properties)} of 1.20.1. */
    public static FallingBlock create(BlockBehaviour.Properties properties) {
        return new LegacyFallingBlock(properties);
    }
}
