package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockBush;
import legacyconnector.v1_12_2.net.minecraft.block.BlockLeaves;
import legacyconnector.v1_12_2.net.minecraft.block.BlockLiquid;
import legacyconnector.v1_12_2.net.minecraft.block.BlockLog;
import legacyconnector.v1_12_2.net.minecraft.block.BlockVine;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenerator;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureBoundingBox;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureComponent;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureVillagePieces;
import legacyconnector.v1_12_2.net.minecraftforge.common.IPlantable;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.IFluidBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.LegacyModRecord;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.core.worldgen.LegacyStructureClasses;
import org.kylebeep.legacyconnector.core.worldgen.LegacyStructureClasses.Kind;
import static org.kylebeep.legacyconnector.core.worldgen.StoppedRun.stoppable;
import org.kylebeep.legacyconnector.core.worldgen.StructurePreviews;
import org.kylebeep.legacyconnector.util.Declared;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block;

/**
 * The structure classes of 1.12.2 mods ({@link LegacyStructureClasses}), the counterpart of the 1.7.10 family: world generators that extend
 * {@code WorldGenerator} itself, and structure components other than village houses. A generator is built by {@code generate(World, Random,
 * BlockPos)}; a component is laid out by the first of its constructors of a known form, continued like a structure start and built whole.
 */
public final class StructureClasses1122 implements LegacyStructureClasses.Family {
    static final StructureClasses1122 INSTANCE = new StructureClasses1122();
    /** Pieces a component may add by continuing its layout, at most. */
    private static final int MAX_PIECES = 256;

    private StructureClasses1122() {}

    @Override
    public boolean owns(LegacyModRecord mod) {
        return "1.12.2".equals(LegacyMods.family(mod.version));
    }

    @Override
    public Kind kind(String apiClass) {
        Class<?> c;
        try {
            c = Class.forName(apiClass.replace('/', '.'), false, StructureClasses1122.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError | RuntimeException e) {
            return null;
        }
        if (StructureComponent.class.isAssignableFrom(c)) return StructureVillagePieces.Village.class.isAssignableFrom(c) ? null : Kind.COMPONENT;
        // only WorldGenerator itself: the API's tree, plant, ore and lake generators are bases of what is no structure
        return c == WorldGenerator.class ? Kind.GENERATOR : null;
    }

    @Override
    public List<StructurePreviews.Ground> grounds(String namespace) {
        List<StructurePreviews.Ground> out = new ArrayList<>();
        for (Biome biome : LegacyBiomes1122.modBiomes()) {
            var id = BiomeBridge1122.modernId(biome);
            if (!id.getNamespace().equals(namespace) || biome.topBlock == null) continue;
            BlockState top = StatesBridge1122.toModern(biome.topBlock);
            if (top != null && !top.isAir()) out.add(new StructurePreviews.Ground(top, ResourceKey.create(Registries.BIOME, id)));
        }
        return out;
    }

    @Override
    public boolean place(WorldGenLevel level, Class<?> type, Kind kind, BlockPos pos, long seed) {
        try {
            return build(WorldBridge1122.wrap(level), type, kind, pos, new Random(seed));
        } finally {
            if (!(level instanceof Level)) WorldBridge1122.mcc$releaseRegion();
        }
    }

    private static boolean build(World world, Class<?> type, Kind kind, BlockPos pos, Random rand) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (kind == Kind.GENERATOR) {
            WorldGenerator generator = (WorldGenerator) construct(type, rand, x, y, z, true);
            return generator != null && stoppable(generator, () -> world.mcc$untilStopped(() -> generator.generate(world, rand, new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(x, y, z))));
        }
        StructureComponent first = (StructureComponent) construct(type, rand, x, y, z, false);
        if (first == null || first.getBoundingBox() == null) return false;
        List<StructureComponent> pieces = new ArrayList<>();
        pieces.add(first);
        try {
            first.buildComponent(first, pieces, rand);
        } catch (RuntimeException | LinkageError e) {
            // a component that only continues inside its mod's own start: built alone
        }
        boolean built = false;
        for (int n = 0; n < pieces.size() && n < MAX_PIECES; n++) {
            StructureComponent c = pieces.get(n);
            if (c == null || c.getBoundingBox() == null) continue;
            StructureBoundingBox b = c.getBoundingBox();
            // the whole footprint at once, every height
            built |= stoppable(c, () -> world.mcc$untilStopped(() -> c.addComponentParts(world, rand, new StructureBoundingBox(b.minX, 0, b.minZ, b.maxX, 511, b.maxZ))));
        }
        return built;
    }

    /** An instance by the first constructor of a known form, or null. */
    private static Object construct(Class<?> type, Random rand, int x, int y, int z, boolean generator) {
        for (Constructor<?> k : Declared.constructors(type)) {
            Object[] args = arguments(k.getParameterTypes(), rand, x, y, z, generator);
            if (args == null) continue;
            try {
                k.setAccessible(true);
                return k.newInstance(args);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                // the next form
            }
        }
        return null;
    }

    static Object[] arguments(Class<?>[] p, Random rand, int x, int y, int z, boolean generator) {
        if (generator) {
            if (p.length == 0) return new Object[0];
            return matches(p, boolean.class) ? new Object[] {false} : null;
        }
        if (matches(p, Random.class, int.class, int.class)) return new Object[] {rand, x, z};
        if (matches(p, Random.class, int.class, int.class, int.class)) return new Object[] {rand, x, y, z};
        // the number in front is 1.12.2's component type, 0 for a first piece
        if (matches(p, int.class, Random.class, int.class, int.class)) return new Object[] {0, rand, x, z};
        if (matches(p, int.class, Random.class, int.class, int.class, int.class)) return new Object[] {0, rand, x, y, z};
        if (matches(p, EnumFacing.class, Random.class, int.class, int.class)) return new Object[] {EnumFacing.byHorizontalIndex(rand.nextInt(4)), rand, x, z};
        return null;
    }

    private static boolean matches(Class<?>[] p, Class<?>... want) {
        return Arrays.equals(p, want);
    }

    /** Blocks of mods that terrain, trees and plants are made of: they do not make a generator's build a structure. */
    static boolean natural(BlockState state) {
        if (!(state.getBlock() instanceof Legacy1122Block a)) return false;
        Block b = a.legacy();
        if (b instanceof BlockLog || b instanceof BlockLeaves || b instanceof BlockBush || b instanceof BlockVine || b instanceof BlockLiquid
                || b instanceof IFluidBlock || b instanceof IPlantable) {
            return true;
        }
        Material m = b.getMaterialLegacy();
        return m == Material.LEAVES || m == Material.PLANTS || m == Material.VINE || m == Material.GRASS || m == Material.GROUND || m == Material.SAND
                || m == Material.SNOW || m == Material.ICE || m == Material.PACKED_ICE || m == Material.GOURD || m == Material.CACTUS || m == Material.CORAL
                || m == Material.WATER || m == Material.LAVA;
    }
}
