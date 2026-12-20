package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.kylepitcock.legacyconnector.mixin.PoiTypesRegisterAccess;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ReshapedInvokers1201;
import org.jetbrains.annotations.Nullable;

/**
 * 1.19.2 game methods that mods reach through their own {@code @Invoker}s and that 1.21.1 reshaped (rows of {@code forward/1.19.2/mc-calls.tsv}; the
 * loader stands the invoker in with these, as it does a plain call of the method).
 */
public final class Invokers1192 {
    private Invokers1192() {}

    /**
     * 1.19.2 {@code PoiTypes.registerBlockStates(holder)}: the type's block states point at it (a mod adding states to a type after the game made it).
     * 1.21.1 takes the states as a second argument; they are the type's own matching states, as 1.19.2 read them.
     */
    public static void poiRegisterBlockStates(Holder<PoiType> holder) {
        PoiTypesRegisterAccess.legacyconnector$registerBlockStates(holder, holder.value().matchingStates());
    }

    /**
     * 1.19.2 {@code NoiseBasedChunkGenerator.noises}, the noise parameter registry the generator was built with (its codec retrieved it from the
     * registries; a subclass's codec hands it back the same way). 1.21.1 generators read the noises from the random state; the registry is the
     * server's own. Null before a server runs.
     */
    public static net.minecraft.core.Registry<net.minecraft.world.level.levelgen.synth.NormalNoise.NoiseParameters> noiseGeneratorNoises(
            net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator generator) {
        net.minecraft.server.MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.NOISE);
    }

    /** Forge 1.19.2's instance {@code AbstractFurnaceBlockEntity.canBurn(recipe, items, maxStackSize)}, with the furnace level's registries. */
    public static boolean furnaceCanBurn(AbstractFurnaceBlockEntity furnace, @Nullable Recipe<?> recipe, NonNullList<ItemStack> items, int maxStackSize) {
        if (furnace.getLevel() == null) return false;
        return ReshapedInvokers1201.furnaceCanBurn(furnace, furnace.getLevel().registryAccess(), recipe, items, maxStackSize);
    }
}
