package org.kylebeep.legacyconnector.v1_14_4.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** Members Minecraft 1.14.2 and 1.14.3 had under ids 1.14.4 gave up (stage Z0's call table names them). */
public final class Old1143 {
    private Old1143() {}

    /** {@code World.func_217396_m(pos)}: the client draws the block anew (1.14.4 asks with the old and the new state; two different ones force it). */
    public static void redraw(Level level, BlockPos pos) {
        level.setBlocksDirty(pos, Blocks.AIR.defaultBlockState(), level.getBlockState(pos));
    }

    /** {@code MinecraftServer.getLevelName()} of 1.14. */
    public static String levelName(net.minecraft.server.MinecraftServer server) {
        return server.getWorldData().getLevelName();
    }
}
