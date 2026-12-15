package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.function.Supplier;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * 1.16's {@code SurfaceBuilder}. 1.18 replaced per-biome surface builders by the dimension's surface rules, so a builder here only carries its name
 * and the constants mods read keep their 1.16 blocks ({@link ConfiguredSurfaceBuilder1165}). A mod's own subclass constructs but is never asked to
 * build a surface.
 */
public class SurfaceBuilder1165 {
    public static final SurfaceBuilderConfig1165 CONFIG_PODZOL = config(Blocks.PODZOL, Blocks.DIRT, Blocks.GRAVEL);
    public static final SurfaceBuilderConfig1165 CONFIG_GRAVEL = config(Blocks.GRAVEL, Blocks.GRAVEL, Blocks.GRAVEL);
    public static final SurfaceBuilderConfig1165 CONFIG_GRASS = config(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.GRAVEL);
    public static final SurfaceBuilderConfig1165 CONFIG_STONE = config(Blocks.STONE, Blocks.STONE, Blocks.GRAVEL);
    public static final SurfaceBuilderConfig1165 CONFIG_COARSE_DIRT = config(Blocks.COARSE_DIRT, Blocks.DIRT, Blocks.GRAVEL);
    public static final SurfaceBuilderConfig1165 CONFIG_DESERT = config(Blocks.SAND, Blocks.SAND, Blocks.GRAVEL);
    public static final SurfaceBuilderConfig1165 CONFIG_OCEAN_SAND = config(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.SAND);
    public static final SurfaceBuilderConfig1165 CONFIG_FULL_SAND = config(Blocks.SAND, Blocks.SAND, Blocks.SAND);
    public static final SurfaceBuilderConfig1165 CONFIG_BADLANDS = config(Blocks.RED_SAND, Blocks.WHITE_TERRACOTTA, Blocks.GRAVEL);
    public static final SurfaceBuilderConfig1165 CONFIG_MYCELIUM = config(Blocks.MYCELIUM, Blocks.DIRT, Blocks.GRAVEL);
    public static final SurfaceBuilderConfig1165 CONFIG_HELL = config(Blocks.NETHERRACK, Blocks.NETHERRACK, Blocks.NETHERRACK);
    public static final SurfaceBuilderConfig1165 CONFIG_CRIMSON_FOREST = config(Blocks.CRIMSON_NYLIUM, Blocks.NETHERRACK, Blocks.NETHER_WART_BLOCK);
    public static final SurfaceBuilderConfig1165 CONFIG_WARPED_FOREST = config(Blocks.WARPED_NYLIUM, Blocks.NETHERRACK, Blocks.WARPED_WART_BLOCK);
    public static final SurfaceBuilderConfig1165 CONFIG_SOUL_SAND_VALLEY = config(Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.GRAVEL);
    public static final SurfaceBuilderConfig1165 CONFIG_BASALT_DELTAS = config(Blocks.BLACKSTONE, Blocks.BASALT, Blocks.MAGMA_BLOCK);
    public static final SurfaceBuilderConfig1165 CONFIG_THEEND = config(Blocks.END_STONE, Blocks.END_STONE, Blocks.END_STONE);

    public static final SurfaceBuilder1165 DEFAULT = new SurfaceBuilder1165("default");
    public static final SurfaceBuilder1165 MOUNTAIN = new SurfaceBuilder1165("mountain");
    public static final SurfaceBuilder1165 SHATTERED_SAVANNA = new SurfaceBuilder1165("shattered_savanna");
    public static final SurfaceBuilder1165 GRAVELLY_MOUNTAIN = new SurfaceBuilder1165("gravelly_mountain");
    public static final SurfaceBuilder1165 GIANT_TREE_TAIGA = new SurfaceBuilder1165("giant_tree_taiga");
    public static final SurfaceBuilder1165 SWAMP = new SurfaceBuilder1165("swamp");
    public static final SurfaceBuilder1165 BADLANDS = new SurfaceBuilder1165("badlands");
    public static final SurfaceBuilder1165 WOODED_BADLANDS = new SurfaceBuilder1165("wooded_badlands");
    public static final SurfaceBuilder1165 ERODED_BADLANDS = new SurfaceBuilder1165("eroded_badlands");
    public static final SurfaceBuilder1165 FROZEN_OCEAN = new SurfaceBuilder1165("frozen_ocean");
    public static final SurfaceBuilder1165 NETHER = new SurfaceBuilder1165("nether");
    public static final SurfaceBuilder1165 NETHER_FOREST = new SurfaceBuilder1165("nether_forest");
    public static final SurfaceBuilder1165 SOUL_SAND_VALLEY = new SurfaceBuilder1165("soul_sand_valley");
    public static final SurfaceBuilder1165 BASALT_DELTAS = new SurfaceBuilder1165("basalt_deltas");
    public static final SurfaceBuilder1165 NOPE = new SurfaceBuilder1165("nope");

    private final String name;

    /** 1.16's constructor took the config codec; a mod's subclass passes one. */
    public SurfaceBuilder1165(Object codec) {
        this.name = codec instanceof String s ? s : getClass().getName();
    }

    private static SurfaceBuilderConfig1165 config(Block top, Block under, Block underwater) {
        return new SurfaceBuilderConfig1165(top.defaultBlockState(), under.defaultBlockState(), underwater.defaultBlockState());
    }

    /** 1.16 {@code configured(config)}. */
    public ConfiguredSurfaceBuilder1165 configured(SurfaceBuilderConfiguration1165 config) {
        return new ConfiguredSurfaceBuilder1165(this, config);
    }

    /** 1.16 {@code BiomeGenerationSettings.getSurfaceBuilder()}: the default overworld surface the dimension's rules give every biome now. */
    public static Supplier<ConfiguredSurfaceBuilder1165> surfaceBuilderOf(BiomeGenerationSettings settings) {
        return () -> ConfiguredSurfaceBuilder1165.named("grass");
    }

    /** 1.16 {@code BiomeGenerationSettings.getSurfaceBuilderConfig()}: grass over dirt, gravel under water. */
    public static SurfaceBuilderConfiguration1165 surfaceConfigOf(BiomeGenerationSettings settings) {
        return CONFIG_GRASS;
    }

    @Override
    public String toString() {
        return "SurfaceBuilder[" + name + "]";
    }
}
