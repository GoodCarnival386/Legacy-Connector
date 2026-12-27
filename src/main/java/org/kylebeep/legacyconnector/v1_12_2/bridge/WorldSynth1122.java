package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.kylebeep.legacyconnector.core.synth.Synth;

/**
 * Area W (world, chunks, world generation, structures) methods whose legacy signatures name classes only the synthesizer provides
 * (spawn placement types, door and plant enums...), answered with their real behaviour through {@link Synth#addStaticMethod} /
 * {@link Synth#addInstanceMethod}.
 */
public final class WorldSynth1122 {
    private WorldSynth1122() {}

    private static String enumName(Object o) {
        return o instanceof Enum<?> e ? e.name() : o == null ? null : String.valueOf(o);
    }

    public static void register() {
        Synth.addStaticMethod("net.minecraft.world.WorldEntitySpawner.canCreatureTypeSpawnAtLocation", args -> {
            if (args.length < 3 || !(args[1] instanceof World world) || !(args[2] instanceof BlockPos pos)) return Synth.NONE;
            return canCreatureTypeSpawnAtLocation(args[0], world, pos);
        });
        Synth.addInstanceMethod("net.minecraft.world.gen.feature.WorldGenDoublePlant.setPlantType", (self, args) -> {
            if (!(self instanceof legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenDoublePlant gen) || args.length < 1) return Synth.NONE;
            gen.mcc$setPlantType(enumName(args[0]));
            return null;
        });
    }

    /**
     * 1.12's spawn placement check: inside the world border, and what the placement type says ({@link RuntimeApis1122#placementAllows}).
     */
    public static boolean canCreatureTypeSpawnAtLocation(Object type, World world, BlockPos pos) {
        var level = world.mcc$access();
        if (level == null || pos == null) return false;
        try {
            return level.getWorldBorder().isWithinBounds(pos.mcc$modern()) && RuntimeApis1122.placementAllows(type, world, pos);
        } catch (Throwable t) {
            return false;
        }
    }
}
