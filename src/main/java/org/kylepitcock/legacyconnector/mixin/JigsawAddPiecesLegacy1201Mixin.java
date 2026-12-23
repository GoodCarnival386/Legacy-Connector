package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasBinding;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import org.kylepitcock.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.JigsawHooks1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A structure with pool aliases, padding or liquid settings (none in 1.20.1) is not handed to a mod's hook of the old call, which would drop them. */
@Mixin(value = JigsawStructure.class, priority = 2000)
public abstract class JigsawAddPiecesLegacy1201Mixin {
    @Shadow @Final private List<PoolAliasBinding> poolAliases;
    @Shadow @Final private DimensionPadding dimensionPadding;
    @Shadow @Final private LiquidSettings liquidSettings;

    @WrapOperation(method = "findGenerationPoint", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/pools/JigsawPlacement;addPieces(Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;Lnet/minecraft/core/Holder;Ljava/util/Optional;ILnet/minecraft/core/BlockPos;ZLjava/util/Optional;ILnet/minecraft/world/level/levelgen/structure/pools/alias/PoolAliasLookup;Lnet/minecraft/world/level/levelgen/structure/pools/DimensionPadding;Lnet/minecraft/world/level/levelgen/structure/templatesystem/LiquidSettings;)Ljava/util/Optional;"), require = 0)
    private Optional<Structure.GenerationStub> legacyconnector$modernStructures(Structure.GenerationContext context, Holder<StructureTemplatePool> pool,
            Optional<ResourceLocation> start, int depth, BlockPos pos, boolean expansion, Optional<Heightmap.Types> heightmap, int distance,
            PoolAliasLookup aliases, DimensionPadding padding, LiquidSettings liquids, Operation<Optional<Structure.GenerationStub>> original) {
        if (JigsawHooks1201.modern(poolAliases, dimensionPadding, liquidSettings)
                && LegacyHookTargets.hooksAny("net/minecraft/world/level/levelgen/structure/structures/JigsawStructure", Set.of("findGenerationPoint"))) {
            return JigsawPlacement.addPieces(context, pool, start, depth, pos, expansion, heightmap, distance, aliases, padding, liquids);
        }
        return original.call(context, pool, start, depth, pos, expansion, heightmap, distance, aliases, padding, liquids);
    }
}
