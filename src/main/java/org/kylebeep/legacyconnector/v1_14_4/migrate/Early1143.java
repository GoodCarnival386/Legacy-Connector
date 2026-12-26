package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.Event$Result;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.loading.moddiscovery.NightConfigWrapper;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforgespi.language.IConfigurable;
import net.neoforged.neoforgespi.language.IModInfo;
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

    /** The {@code IConfigurable} over a mod's data. */
    public static IConfigurable modData(UnmodifiableConfig config) {
        return new NightConfigWrapper(config);
    }

    /** {@code modInfo.getModConfig()}: the mod's own table of its file, empty when the loader keeps it in another form. */
    public static UnmodifiableConfig modConfig(IModInfo info) {
        if (info.getConfig() instanceof NightConfigWrapper wrapper) {
            UnmodifiableConfig config = ObfuscationReflectionHelper.getPrivateValue(NightConfigWrapper.class, wrapper, "config");
            if (config != null) return config;
        }
        Config own = Config.inMemory();
        own.set("modId", info.getModId());
        return own;
    }

    private static MobSpawnType kind(BaseSpawner spawner) {
        return spawner == null ? MobSpawnType.NATURAL : MobSpawnType.SPAWNER;
    }
}
