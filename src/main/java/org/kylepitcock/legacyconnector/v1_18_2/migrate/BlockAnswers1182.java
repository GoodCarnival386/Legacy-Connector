package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What an older block answered by overriding a method and 1.21.1 keeps in the block's properties or states: how far it is moved off the block's middle
 * ({@code getOffsetType()}, until 1.18.2) and its loot table ({@code getLootTable()}, until 1.15.2, final since). The game never calls such an override, so
 * a mod's flowers stood in rows and its wall torches dropped nothing. The classes are marked by the stages' mc-bridges.tsv and asked once at common setup.
 */
public final class BlockAnswers1182 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Blocks");

    private BlockAnswers1182() {}

    public interface OffsetSource {
        BlockBehaviour.OffsetType getOffsetType();
    }

    public interface LootSource {
        ResourceLocation getLootTable();
    }

    /** {@code Block.handleRain(level, pos)}, until 1.16.5. */
    public interface RainSource {
        void handleRain(Level level, BlockPos pos);
    }

    /** Asks every marked block; a mod method that throws costs only its own block. */
    public static void apply() {
        for (Block block : BuiltInRegistries.BLOCK) {
            try {
                if (block instanceof OffsetSource s) offset(block, s.getOffsetType());
                if (block instanceof LootSource s) loot(block, s.getLootTable());
            } catch (RuntimeException | LinkageError e) {
                LOG.warn("Offset or loot table of block {} could not be read: {}", BuiltInRegistries.BLOCK.getKey(block), e.toString());
            }
        }
    }

    static void offset(Block block, BlockBehaviour.OffsetType type) {
        if (type == null) return;
        BlockBehaviour.OffsetFunction function = BlockBehaviour.Properties.of().offsetType(type).offsetFunction;
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            // the state's cache refuses an offset on a block that collides unless its shape is dynamic (as the older versions' did)
            if (function != null && !block.hasDynamicShape() && !state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) continue;
            state.offsetFunction = function;
        }
    }

    static void loot(Block block, ResourceLocation table) {
        if (table != null) block.drops = ResourceKey.create(Registries.LOOT_TABLE, table);
    }

    /** {@code handlePrecipitation} of a block with 1.16's method, which was called for rain only. */
    public static void precipitation(Object self, BlockState state, Level level, BlockPos pos, Biome.Precipitation precipitation) {
        if (precipitation == Biome.Precipitation.RAIN) ((RainSource) self).handleRain(level, pos);
    }

    /** {@code block.handleRain(level, pos)}: the mod's method, else the game's. */
    public static void handleRain(Block block, Level level, BlockPos pos) {
        if (block instanceof RainSource s) s.handleRain(level, pos);
        else block.handlePrecipitation(level.getBlockState(pos), level, pos, Biome.Precipitation.RAIN);
    }

    /** {@code super.handleRain(level, pos)}: nothing, as in 1.16's {@code Block}. */
    public static void superHandleRain(Object block, Level level, BlockPos pos) {}
}
