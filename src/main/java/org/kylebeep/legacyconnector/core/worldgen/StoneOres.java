package org.kylebeep.legacyconnector.core.worldgen;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The stone form of an ore in deepslate. Where an old mod's generator is shown deepslate as stone it is shown the ores in it as the ores it knows too: a
 * generator that lays its own rock over ores and puts its own form of each there asks for iron ore, and left every deepslate iron ore as a hole in its rock.
 */
public final class StoneOres {
    private StoneOres() {}

    /** Deepslate ore to stone ore. Filled at the first question, which world generation asks: the registries are complete by then. */
    private static volatile Map<Block, BlockState> forms;

    /** The stone ore of a deepslate ore, any other state as it is. */
    public static BlockState of(BlockState state) {
        Map<Block, BlockState> now = forms;
        if (now == null) forms = now = find();
        BlockState stone = now.get(state.getBlock());
        return stone == null ? state : stone;
    }

    /** {@code deepslate_iron_ore} belongs to {@code iron_ore} of the same mod, as the game and today's mods name them. */
    private static Map<Block, BlockState> find() {
        Map<Block, BlockState> found = new IdentityHashMap<>();
        for (Map.Entry<net.minecraft.resources.ResourceKey<Block>, Block> e : BuiltInRegistries.BLOCK.entrySet()) {
            ResourceLocation id = e.getKey().location();
            String stone = stoneName(id.getPath());
            if (stone == null) continue;
            Block block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), stone)).orElse(null);
            if (block != null) found.put(e.getValue(), block.defaultBlockState());
        }
        return found;
    }

    /** Null for a name that is no deepslate ore's. */
    static String stoneName(String path) {
        return path.startsWith("deepslate_") && path.endsWith("_ore") ? path.substring("deepslate_".length()) : null;
    }
}
