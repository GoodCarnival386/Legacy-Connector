package org.kylepitcock.legacyconnector.v1_17_1.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.stream.Stream;

/** The two 1.17 decorators 1.18 dropped, as placement modifiers of the layer ({@code legacyconnector:heightmap_spread_double_1171}, {@code spread_32_above_1171}). */
public final class Placements1171 {
    private Placements1171() {
    }

    public static final PlacementModifierType<HeightmapSpreadDouble> HEIGHTMAP_SPREAD_DOUBLE = () -> HeightmapSpreadDouble.CODEC;
    public static final PlacementModifierType<Spread32Above> SPREAD_32_ABOVE = () -> Spread32Above.CODEC;

    static void register(IEventBus modBus) {
        DeferredRegister<PlacementModifierType<?>> types = DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, "legacyconnector");
        types.register("heightmap_spread_double_1171", () -> HEIGHTMAP_SPREAD_DOUBLE);
        types.register("spread_32_above_1171", () -> SPREAD_32_ABOVE);
        types.register(modBus);
    }

    /** 1.17's heightmap_spread_double: a height between the world's bottom and twice the heightmap's height above it. */
    public static final class HeightmapSpreadDouble extends PlacementModifier {
        static final MapCodec<HeightmapSpreadDouble> CODEC = Heightmap.Types.CODEC.fieldOf("heightmap").xmap(HeightmapSpreadDouble::new, h -> h.heightmap);
        private final Heightmap.Types heightmap;

        public HeightmapSpreadDouble(Heightmap.Types heightmap) {
            this.heightmap = heightmap;
        }

        @Override
        public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos pos) {
            int bottom = context.getLevel().getMinBuildHeight();
            int height = context.getHeight(heightmap, pos.getX(), pos.getZ());
            if (height <= bottom) return Stream.of();
            return Stream.of(new BlockPos(pos.getX(), bottom + random.nextInt((height - bottom) * 2), pos.getZ()));
        }

        @Override
        public PlacementModifierType<?> type() {
            return HEIGHTMAP_SPREAD_DOUBLE;
        }
    }

    /** 1.17's spread_32_above: a height between 0 and 32 above the position's. */
    public static final class Spread32Above extends PlacementModifier {
        public static final Spread32Above INSTANCE = new Spread32Above();
        static final MapCodec<Spread32Above> CODEC = MapCodec.unit(() -> INSTANCE);

        @Override
        public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos pos) {
            return Stream.of(pos.atY(random.nextInt(Math.max(pos.getY(), 0) + 32)));
        }

        @Override
        public PlacementModifierType<?> type() {
            return SPREAD_32_ABOVE;
        }
    }
}
