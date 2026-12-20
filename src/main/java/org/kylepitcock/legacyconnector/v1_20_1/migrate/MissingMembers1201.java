package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StemBlock;

/**
 * Minecraft 1.20.1 methods that 1.21.1 removed or reshaped, for translated mods' calls ({@code mc-calls.tsv}): each does what the 1.20.1 method did,
 * through the 1.21.1 API (bundle contents are a data component, spawn placement checks moved to the placement type).
 */
public final class MissingMembers1201 {
    private MissingMembers1201() {
    }

    private static BundleContents contents(ItemStack bundle) {
        BundleContents c = bundle.get(DataComponents.BUNDLE_CONTENTS);
        return c == null ? BundleContents.EMPTY : c;
    }

    /** 1.20.1 {@code BundleItem.add(bundle, stack)}: puts what fits into the bundle and answers that count (the caller shrinks its stack by it). */
    public static int bundleAdd(ItemStack bundle, ItemStack stack) {
        if (bundle.isEmpty() || stack.isEmpty() || !stack.getItem().canFitInsideContainerItems()) return 0;
        BundleContents.Mutable mutable = new BundleContents.Mutable(contents(bundle));
        int added = mutable.tryInsert(stack.copy());
        if (added > 0) bundle.set(DataComponents.BUNDLE_CONTENTS, mutable.toImmutable());
        return added;
    }

    /** 1.20.1 {@code BundleItem.removeOne(bundle)}: takes the stack put in last out of the bundle. */
    public static Optional<ItemStack> bundleRemoveOne(ItemStack bundle) {
        BundleContents.Mutable mutable = new BundleContents.Mutable(contents(bundle));
        ItemStack removed = mutable.removeOne();
        if (removed == null) return Optional.empty();
        bundle.set(DataComponents.BUNDLE_CONTENTS, mutable.toImmutable());
        return Optional.of(removed);
    }

    /** 1.20.1 {@code BundleItem.getContents(bundle)}: copies of the stacks in the bundle. */
    public static Stream<ItemStack> bundleContents(ItemStack bundle) {
        return contents(bundle).itemCopyStream();
    }

    /** Forge 1.20.1 {@code NaturalSpawner.canSpawnAtBody}: the placement type's own position check (1.21.1 asks the type). */
    public static boolean canSpawnAtBody(SpawnPlacementType type, LevelReader level, BlockPos pos, EntityType<?> entityType) {
        return type.isSpawnPositionOk(level, pos, entityType);
    }

    /** 1.20.1 {@code StemBlock.getFruit()}: the block the stem grows (1.21.1 keeps its registry key). */
    public static Block stemFruit(StemBlock stem) {
        return BuiltInRegistries.BLOCK.get(stem.fruit);
    }

    /** 1.20.1 {@code ReloadableServerResources.updateRegistryTags(access)}: 1.21.1 updates the resources' own full registries. */
    public static void updateRegistryTags(net.minecraft.server.ReloadableServerResources resources, net.minecraft.core.RegistryAccess access) {
        resources.updateRegistryTags();
    }

    /**
     * 1.20.1 {@code ReloadableServerResources.loadResources(manager, access, features, commands, level, background, game)}: 1.21.1 takes the layered
     * registry access, from which it loads the reloadable (loot) layer itself. The access the caller loaded against is every layer below the reloadable
     * one, so it becomes the static layer and the layers above stay empty.
     */
    public static java.util.concurrent.CompletableFuture<net.minecraft.server.ReloadableServerResources> loadResources(
            net.minecraft.server.packs.resources.ResourceManager manager, net.minecraft.core.RegistryAccess.Frozen access,
            net.minecraft.world.flag.FeatureFlagSet features, net.minecraft.commands.Commands.CommandSelection commands, int functionLevel,
            java.util.concurrent.Executor background, java.util.concurrent.Executor game) {
        return net.minecraft.server.ReloadableServerResources.loadResources(manager, layeredOf(access), features, commands, functionLevel, background, game);
    }

    /** A layered registry access whose static layer is {@code access} (the layers above it empty). */
    static net.minecraft.core.LayeredRegistryAccess<net.minecraft.server.RegistryLayer> layeredOf(net.minecraft.core.RegistryAccess.Frozen access) {
        return new net.minecraft.core.LayeredRegistryAccess<>(java.util.List.of(net.minecraft.server.RegistryLayer.values()))
                .replaceFrom(net.minecraft.server.RegistryLayer.STATIC, access);
    }

    /** 1.20.1 {@code HolderLookup.filterElements(predicate)}: 1.21.1 offers it on registry lookups, which every lookup a mod is handed is. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static net.minecraft.core.HolderLookup filterElements(net.minecraft.core.HolderLookup lookup, java.util.function.Predicate predicate) {
        return ((net.minecraft.core.HolderLookup.RegistryLookup) lookup).filterElements(predicate);
    }

    /** 1.20.1 {@code EntityEquipmentPredicate.Builder.mainhand(ItemPredicate)}: 1.21.1 takes a predicate builder; the built predicate is stored as is. */
    public static net.minecraft.advancements.critereon.EntityEquipmentPredicate.Builder equipmentMainhand(
            net.minecraft.advancements.critereon.EntityEquipmentPredicate.Builder builder, net.minecraft.advancements.critereon.ItemPredicate predicate) {
        builder.mainhand = java.util.Optional.ofNullable(predicate);
        return builder;
    }

    /** 1.20.1 {@code MobEffectsPredicate.and(effect)}: a copy that also asks for the effect, at any amplifier and duration. */
    public static net.minecraft.advancements.critereon.MobEffectsPredicate effectsAnd(net.minecraft.advancements.critereon.MobEffectsPredicate predicate,
            net.minecraft.world.effect.MobEffect effect) {
        java.util.Map<net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>, net.minecraft.advancements.critereon.MobEffectsPredicate.MobEffectInstancePredicate> map =
                new java.util.LinkedHashMap<>(predicate.effectMap());
        map.put(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), new net.minecraft.advancements.critereon.MobEffectsPredicate.MobEffectInstancePredicate());
        return new net.minecraft.advancements.critereon.MobEffectsPredicate(map);
    }
}
