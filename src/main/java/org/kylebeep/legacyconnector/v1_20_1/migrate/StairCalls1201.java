package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * Stairs up to 1.20.1 passed what happens to them on to the block they are made of: its particles, the step on it, clicks, ticks, its removal. 1.21.1's do
 * none of it, so the stairs of a mod's burning or growing block did nothing. Stairs of a mod hosted in place pass it on as before
 * ({@code StairBaseCalls1201Mixin}); the game's own and those of other mods do not. (The old {@code onPlace} compared the new state with itself and
 * never reached the base; that stays.)
 */
public final class StairCalls1201 {
    /** Made on first use: this class may be loaded before the mixins are in place, and these name classes of the game. */
    private static final class Handles {
        static final MethodHandle TICK = own("tick", void.class, BlockState.class, ServerLevel.class, BlockPos.class, RandomSource.class);
        static final MethodHandle RANDOM_TICK = own("randomTick", void.class, BlockState.class, ServerLevel.class, BlockPos.class, RandomSource.class);
        static final MethodHandle TICKS_RANDOMLY = own("isRandomlyTicking", boolean.class, BlockState.class);
    }

    private StairCalls1201() {}

    private static MethodHandle own(String name, Class<?> returns, Class<?>... params) {
        MethodHandle handle = OwnMethods1201.declared(BlockBehaviour.class, name, returns, params);
        if (handle == null) throw new IllegalStateException("BlockBehaviour." + name);
        return handle;
    }

    /** Whether the mod that registered the stair is one of 1.13.2 to 1.20.1. */
    public static boolean passesOn(Block stair) {
        return LegacyCallers.hostedInPlace(BuiltInRegistries.BLOCK.getKey(stair).getNamespace());
    }

    /** The three below ask the block itself with any state: the base was asked with the stair's. */
    public static boolean ticksRandomly(Block block, BlockState state) {
        return (Boolean) OwnMethods1201.invoke(Handles.TICKS_RANDOMLY, block, state);
    }

    public static void randomTick(Block block, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        OwnMethods1201.invoke(Handles.RANDOM_TICK, block, state, level, pos, random);
    }

    public static void tick(Block block, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        OwnMethods1201.invoke(Handles.TICK, block, state, level, pos, random);
    }
}
