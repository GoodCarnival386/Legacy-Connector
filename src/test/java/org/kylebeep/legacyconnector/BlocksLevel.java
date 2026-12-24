package org.kylebeep.legacyconnector;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A server level that is nothing but the blocks put into it; made without its constructor. */
public final class BlocksLevel extends ServerLevel implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
    /** The mixin that gives levels and entities their view slot is not applied in a unit test. */
    private Object view;
    private Map<BlockPos, BlockState> blocks;

    private BlocksLevel() {
        super(null, null, null, null, null, null, null, false, 0, null, false, null);
    }

    public static BlocksLevel of(Map<BlockPos, BlockState> blocks) throws ReflectiveOperationException {
        var level = Allocated.of(BlocksLevel.class);
        level.blocks = new HashMap<>(blocks);
        return level;
    }

    @Override
    public Object legacyconnector$slot1710() {
        return view;
    }

    @Override
    public void legacyconnector$setSlot1710(Object value) {
        view = value;
    }

    /** There is no server to ask. */
    @Override
    public long getSeed() {
        return 0L;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
    }

    @Override
    public net.minecraft.core.RegistryAccess registryAccess() {
        return net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasChunksAt(int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
        return true;
    }
}
