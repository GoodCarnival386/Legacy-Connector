package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.lang.invoke.MethodHandle;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OwnMethods1201;

/**
 * 1.13's questions a {@code Block} answered about one of its states ({@code isBlockNormalCube(state)} and its like), which 1.14 dropped. A block of a mod
 * that overrides one keeps the method under its 1.13 id, and it is asked here; every other block gets 1.13's {@code Block} formula over what the state
 * says today. The {@code plain} forms are {@code super.…}: they never ask the override.
 */
public final class BlockQueries1132 {
    private BlockQueries1132() {}

    private static final Map<String, Optional<MethodHandle>> OWN = new ConcurrentHashMap<>();

    public static boolean isBlockNormalCube(Object block, BlockState state) {
        MethodHandle own = own(block, "func_149637_q", boolean.class, BlockState.class);
        return own != null ? (Boolean) OwnMethods1201.invoke(own, block, state) : plainBlockNormalCube(block, state);
    }

    public static boolean plainBlockNormalCube(Object block, BlockState state) {
        return state.blocksMotion() && Blocks1132.isFullCube(state);
    }

    public static boolean isNormalCube(Object block, BlockState state) {
        MethodHandle own = own(block, "func_149721_r", boolean.class, BlockState.class);
        return own != null ? (Boolean) OwnMethods1201.invoke(own, block, state) : plainNormalCube(block, state);
    }

    public static boolean plainNormalCube(Object block, BlockState state) {
        return Blocks1132.superNormalCube(block, state); // a block that gives redstone power itself is none
    }

    public static boolean isTopSolid(Object block, BlockState state) {
        MethodHandle own = own(block, "func_185481_k", boolean.class, BlockState.class);
        return own != null ? (Boolean) OwnMethods1201.invoke(own, block, state) : plainTopSolid(block, state);
    }

    public static boolean plainTopSolid(Object block, BlockState state) {
        return state.canOcclude() && Blocks1132.isFullCube(state);
    }

    public static boolean causesSuffocation(Object block, BlockState state) {
        MethodHandle own = own(block, "func_176214_u", boolean.class, BlockState.class);
        return own != null ? (Boolean) OwnMethods1201.invoke(own, block, state) : plainBlockNormalCube(block, state);
    }

    public static boolean isAir(Object block, BlockState state) {
        MethodHandle own = own(block, "func_200293_a", boolean.class, BlockState.class);
        return own != null ? (Boolean) OwnMethods1201.invoke(own, block, state) : state.isAir();
    }

    public static boolean plainAir(Object block, BlockState state) {
        return state.isAir();
    }

    public static boolean canEntitySpawn(Object block, BlockState state, Entity entity) {
        MethodHandle own = own(block, "func_189872_a", boolean.class, BlockState.class, Entity.class);
        return own == null || (Boolean) OwnMethods1201.invoke(own, block, state, entity);
    }

    public static boolean plainCanEntitySpawn(Object block, BlockState state, Entity entity) {
        return true;
    }

    public static ItemStack silkTouchDrop(Object block, BlockState state) {
        MethodHandle own = own(block, "func_180643_i", ItemStack.class, BlockState.class);
        return own != null ? (ItemStack) OwnMethods1201.invoke(own, block, state) : plainSilkTouchDrop(block, state);
    }

    public static ItemStack plainSilkTouchDrop(Object block, BlockState state) {
        return new ItemStack(state.getBlock());
    }

    /** The mod's override of one of these on the block's class (or a class of the mod above it), or null. */
    static MethodHandle own(Object block, String name, Class<?> returns, Class<?>... params) {
        if (block == null) return null;
        Class<?> type = block.getClass();
        return OWN.computeIfAbsent(type.getName() + '#' + name + '@' + System.identityHashCode(type), key -> {
            OwnMethods1201.Own found = OwnMethods1201.nearest(type, OwnMethods1201::belowTheGame, name, returns, params);
            return Optional.ofNullable(found == null ? null : found.handle());
        }).orElse(null);
    }

    /** {@code WorldEntitySpawner.isValidEmptySpawnBlock(state, fluid)}: no full block, no redstone source, no fluid, no rail. */
    public static boolean isEmptySpawnBlock(BlockState state, net.minecraft.world.level.material.FluidState fluid) {
        return !isBlockNormalCube(state.getBlock(), state) && !state.isSignalSource() && fluid.isEmpty() && !state.is(net.minecraft.tags.BlockTags.RAILS);
    }

    public static net.minecraft.world.level.LevelReader reader(net.minecraft.world.level.BlockGetter level) {
        return level instanceof net.minecraft.world.level.LevelReader reader ? reader : null;
    }
}
