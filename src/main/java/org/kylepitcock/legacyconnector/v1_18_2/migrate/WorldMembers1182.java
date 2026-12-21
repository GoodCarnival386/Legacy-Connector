package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * 1.18.2 game members that 1.19 or later moved or removed (forward stage B, mc-calls.tsv). Each answers what 1.18.2's own code answered.
 */
public final class WorldMembers1182 {
    private WorldMembers1182() {}

    /** 1.17-1.18 {@code Mob.getMeleeAttackRangeSqr(target)}: twice the mob's width, squared, plus the target's width (1.20 checks boxes instead). */
    public static double meleeAttackRangeSqr(Mob mob, LivingEntity target) {
        float reach = mob.getBbWidth() * 2.0F;
        return reach * reach + target.getBbWidth();
    }

    /** 1.17-1.18 {@code BehaviorUtils.isWithinMeleeAttackRange(mob, target)}: the squared distance of their positions within {@link #meleeAttackRangeSqr}. */
    public static boolean isWithinMeleeAttackRange(Mob mob, LivingEntity target) {
        return mob.distanceToSqr(target.getX(), target.getY(), target.getZ()) <= meleeAttackRangeSqr(mob, target);
    }

    /** Forge 40's {@code BlockState.getBlockPathType(level, pos)}: the state's path type for no particular mob (NeoForge's takes the mob, nullable). */
    public static PathType blockPathType(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getBlockPathType(level, pos, null);
    }

    /**
     * 1.17-1.18 {@code ChunkMap.readChunk(pos)}: the saved chunk's tag, read now, or null when none is saved (1.21.1's is private and answers a future;
     * the chunk store's own {@code read} is what it reads through).
     */
    public static CompoundTag readChunk(ChunkMap map, ChunkPos pos) {
        try {
            return map.read(pos).join().orElse(null);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * 1.17-1.18 {@code AbstractFurnaceBlockEntity.getTotalCookTime(level, recipeType, container)} (private there, widened by mods' access transformers):
     * the cooking time of the recipe the container's input matches, 200 without one. 1.21.1's takes the furnace block entity.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static int totalCookTime(Level level, net.minecraft.world.item.crafting.RecipeType<?> type, Container container) {
        if (level == null || type == null || container == null) return 200;
        net.minecraft.world.item.crafting.RecipeInput input = org.kylepitcock.legacyconnector.v1_20_1.migrate.BridgeHelpers.input(type, container);
        java.util.Optional<net.minecraft.world.item.crafting.RecipeHolder<?>> found = (java.util.Optional) level.getRecipeManager().getRecipeFor((net.minecraft.world.item.crafting.RecipeType) type, input, level);
        return found.map(h -> h.value() instanceof net.minecraft.world.item.crafting.AbstractCookingRecipe c ? c.getCookingTime() : 200).orElse(200);
    }

    private static final Map<BiomeSource, List<FeatureSorter.StepFeatureData>> FEATURES = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * 1.18.2 {@code BiomeSource.featuresPerStep()}: per generation step, the placed features of the source's biomes in their sorted order, with the
     * index of each (1.19 moved the list to the chunk generator, private). Built as 1.18 and 1.21.1 build it, from the source's possible biomes and
     * their (modified) generation settings; once per source.
     */
    public static List<FeatureSorter.StepFeatureData> featuresPerStep(BiomeSource source) {
        return FEATURES.computeIfAbsent(source, s -> FeatureSorter.buildFeaturesPerStep(List.copyOf(s.possibleBiomes()),
                biome -> biome.value().getGenerationSettings().features(), true));
    }
}
