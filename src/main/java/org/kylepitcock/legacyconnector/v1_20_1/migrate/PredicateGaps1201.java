package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.advancements.critereon.BlockPredicate;
import net.minecraft.advancements.critereon.FluidPredicate;
import net.minecraft.advancements.critereon.LightPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.NbtPredicate;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

/**
 * 1.20.1's block, fluid and light predicates of the advancement conditions. 1.20.1 kept a tag, a set of blocks (one fluid), a state predicate and an
 * NBT predicate as fields, each "any" when absent ({@code ANY} constants); 1.21.1 records keep optional parts and one holder set for tag or blocks.
 */
public final class PredicateGaps1201 {
    private PredicateGaps1201() {}

    /** {@code BlockPredicate.ANY}: no constraint. */
    public static BlockPredicate blockAny() {
        return new BlockPredicate(Optional.empty(), Optional.empty(), Optional.empty());
    }

    /** {@code FluidPredicate.ANY}: no constraint. */
    public static FluidPredicate fluidAny() {
        return new FluidPredicate(Optional.empty(), Optional.empty());
    }

    /** {@code LightPredicate.ANY}: any light level. */
    public static LightPredicate lightAny() {
        return new LightPredicate(MinMaxBounds.Ints.ANY);
    }

    /**
     * {@code new BlockPredicate(tag, blocks, properties, nbt)}; null or "any" parts are absent. A tag and a block set given together match a block that
     * is in both, as in 1.20.1 ({@link TagFilteredHolderSet1201}).
     */
    public static BlockPredicate newBlockPredicate(@Nullable TagKey<Block> tag, @Nullable Set<Block> blocks, @Nullable StatePropertiesPredicate properties,
            @Nullable NbtPredicate nbt) {
        Optional<HolderSet<Block>> set = blocks != null && tag != null
                ? Optional.of(new TagFilteredHolderSet1201<>(blocks.stream().<Holder<Block>>map(Block::builtInRegistryHolder).toList(), tag))
                : blocks != null ? Optional.of(HolderSet.direct(Block::builtInRegistryHolder, List.copyOf(blocks)))
                : tag != null ? Optional.of(BuiltInRegistries.BLOCK.getOrCreateTag(tag)) : Optional.empty();
        return new BlockPredicate(set, state(properties), nbt == null || nbt.tag().isEmpty() ? Optional.empty() : Optional.of(nbt));
    }

    /** {@code new FluidPredicate(tag, fluid, properties)}; null or "any" parts are absent; a tag and a fluid together match the fluid only while it is in the tag. */
    public static FluidPredicate newFluidPredicate(@Nullable TagKey<Fluid> tag, @Nullable Fluid fluid, @Nullable StatePropertiesPredicate properties) {
        Optional<HolderSet<Fluid>> set = fluid != null && tag != null
                ? Optional.of(new TagFilteredHolderSet1201<>(List.<Holder<Fluid>>of(fluid.builtInRegistryHolder()), tag))
                : fluid != null ? Optional.of(HolderSet.direct(fluid.builtInRegistryHolder()))
                : tag != null ? Optional.of(BuiltInRegistries.FLUID.getOrCreateTag(tag)) : Optional.empty();
        return new FluidPredicate(set, state(properties));
    }

    private static Optional<StatePropertiesPredicate> state(@Nullable StatePropertiesPredicate properties) {
        return properties == null || properties.properties().isEmpty() ? Optional.empty() : Optional.of(properties);
    }

    /** {@code BlockPredicate.tag}: the tag the predicate names, else null. */
    @Nullable
    public static TagKey<Block> blockTag(BlockPredicate predicate) {
        if (predicate.blocks().orElse(null) instanceof TagFilteredHolderSet1201<Block> both) return both.tag();
        return predicate.blocks().flatMap(HolderSet::unwrapKey).orElse(null);
    }

    /** {@code BlockPredicate.blocks}: the blocks it lists (not a tag), else null. */
    @Nullable
    public static Set<Block> blockSet(BlockPredicate predicate) {
        if (predicate.blocks().orElse(null) instanceof TagFilteredHolderSet1201<Block> both) {
            return both.members().stream().map(Holder::value).collect(Collectors.toSet());
        }
        return predicate.blocks().flatMap(s -> s.unwrap().right()).map(l -> l.stream().map(Holder::value).collect(Collectors.toSet())).orElse(null);
    }

    /** {@code FluidPredicate.tag}: the tag the predicate names, else null. */
    @Nullable
    public static TagKey<Fluid> fluidTag(FluidPredicate predicate) {
        if (predicate.fluids().orElse(null) instanceof TagFilteredHolderSet1201<Fluid> both) return both.tag();
        return predicate.fluids().flatMap(HolderSet::unwrapKey).orElse(null);
    }

    /** {@code FluidPredicate.fluid}: the one fluid it lists, else null. */
    @Nullable
    public static Fluid fluidFluid(FluidPredicate predicate) {
        if (predicate.fluids().orElse(null) instanceof TagFilteredHolderSet1201<Fluid> both) return both.members().get(0).value();
        return predicate.fluids().flatMap(s -> s.unwrap().right()).filter(l -> l.size() == 1).map(l -> l.get(0).value()).orElse(null);
    }

    /** {@code BlockPredicate.fromJson(json)}: null or JSON null is {@code ANY}. */
    public static BlockPredicate blockFromJson(@Nullable JsonElement json) {
        if (json == null || json.isJsonNull()) return blockAny();
        BlockPredicate p = CritCompat.decode(BlockPredicate.CODEC, json);
        return p == null ? blockAny() : p;
    }

    /** {@code BlockPredicate.serializeToJson()}: {@code ANY} is JSON null, as 1.20.1 wrote it. */
    public static JsonElement blockToJson(BlockPredicate predicate) {
        if (predicate.blocks().isEmpty() && predicate.properties().isEmpty() && predicate.nbt().isEmpty()) return JsonNull.INSTANCE;
        return CritCompat.encode(BlockPredicate.CODEC, predicate);
    }

    /** {@code MinMaxBounds.serializeToJson()} called on the base class: the int or double range's JSON (unbounded is JSON null). */
    public static JsonElement boundsToJson(MinMaxBounds<?> bounds) {
        if (bounds == null || bounds.isAny()) return JsonNull.INSTANCE;
        if (bounds instanceof MinMaxBounds.Ints ints) return Round11Compat.intsToJson(ints);
        return Round11Compat.doublesToJson((MinMaxBounds.Doubles) bounds);
    }

    /**
     * 1.20.1's {@code FolderRepositorySource(folder, type, source)}: 1.21.1 also takes the symlink validator; the game's own one (the game directory's
     * allowed_symlinks.txt), as the game uses for its pack folders. Lives here for want of a pack helper class; the folder is not used.
     */
    public static net.minecraft.world.level.validation.DirectoryValidator packFolderValidator(java.nio.file.Path folder) {
        return net.minecraft.world.level.storage.LevelStorageSource.parseValidator(
                net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().resolve("allowed_symlinks.txt"));
    }
}
