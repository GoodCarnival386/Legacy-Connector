package org.kylebeep.legacyconnector.v1_14_4.migrate;

import legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.Event$Result;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Events1165;

/** Members of the versions before 1.14.4 (1.14.2, 1.14.3 and 1.13.2) that 1.14.4 dropped (forward stage Z0). */
public final class Early1143 {
    private Early1143() {}

    /** {@code world.func_217396_m(pos)}: the client draws the block again, nothing on a server. The block entity's data may have changed, not the state. */
    public static void redraw(Level level, BlockPos pos) {
        if (level.isClientSide) level.setBlocksDirty(pos, Blocks.AIR.defaultBlockState(), level.getBlockState(pos));
    }

    /** {@code ForgeEventFactory.doSpecialSpawn(mob, level, x, y, z, spawner)}. */
    public static boolean doSpecialSpawn(Mob mob, Level level, float x, float y, float z, BaseSpawner spawner) {
        return Events1165.doSpecialSpawn(mob, level, x, y, z, spawner, kind(spawner));
    }

    /** {@code ForgeEventFactory.canEntitySpawn(mob, level, x, y, z, spawner)}. */
    public static Event$Result canEntitySpawn(Mob mob, LevelAccessor level, double x, double y, double z, BaseSpawner spawner) {
        return Events1165.canEntitySpawn(mob, level, x, y, z, spawner, kind(spawner));
    }

    private static MobSpawnType kind(BaseSpawner spawner) {
        return spawner == null ? MobSpawnType.NATURAL : MobSpawnType.SPAWNER;
    }
}
