package org.kylepitcock.legacyconnector.v1_16_5.world;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelSimulatedRW;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Random1182;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Trees1182;

/**
 * Forward stage A1/A2: 1.16's tree parts. A 1.16 trunk placer, foliage placer or tree decorator wrote its blocks into the level itself and recorded
 * their positions in sets ({@code logs}, {@code leaves}, {@code decorations}) and a bounding box; 1.17 gave them a setter instead, which places the
 * block and records it for the tree. Here both meet:
 * <ul>
 * <li>The game calls a 1.16 part through its 1.21.1 method ({@code forward/1.17.1/mc-bridges.tsv}): the part gets the level, a set whose additions
 * hand the block now at that position to the game's setter (so the tree knows its logs, leaves and decorations, and leaves get their distance), and a
 * box.</li>
 * <li>A 1.16 part calls the 1.16 helpers ({@code placeLog}, {@code setBlock}, {@code placeLeavesRow}, ...; {@code forward/1.16.5/mc-calls.tsv}): their
 * 1.16 bodies, or the 1.21.1 method with a setter that writes the block, adds the position to the part's set and grows its box.</li>
 * </ul>
 * The box is no longer the tree's bounds (1.18 dropped it; shapes are updated from the recorded positions): an infinite box, grown like 1.16's.
 */
public final class Trees1165 {
    private Trees1165() {
    }

    // ------------------------------------------------------------------ game -> 1.16 part (bridge arguments)

    /** The logs set a 1.16 trunk placer is given: adding a position hands the block placed there to the tree's trunk setter. */
    public static Set<BlockPos> logs(LevelSimulatedReader level, BiConsumer<BlockPos, BlockState> setter) {
        return new Recording(level, setter::accept);
    }

    /** The leaves set a 1.16 foliage placer is given: adding a position hands the block placed there to the tree's foliage setter. */
    public static Set<BlockPos> leaves(LevelSimulatedReader level, FoliagePlacer.FoliageSetter setter) {
        return new Recording(level, setter::set);
    }

    /** The box a 1.16 part is given (1.16 grew it with each block; nothing reads it now). */
    public static BoundingBox box(BlockPos pos) {
        return new BoundingBox(pos);
    }

    public static BoundingBox foliageBox(FoliagePlacer.FoliageAttachment attachment) {
        return new BoundingBox(attachment.pos());
    }

    /** The arguments of a 1.16 decorator's {@code place(level, random, logs, leaves, decorations, box)}, from 1.21.1's context. */
    public static WorldGenLevel decoratorLevel(TreeDecorator.Context context) {
        return (WorldGenLevel) context.level();
    }

    public static Random decoratorRandom(TreeDecorator.Context context) {
        return Random1182.random(context.random());
    }

    public static List<BlockPos> decoratorLogs(TreeDecorator.Context context) {
        return context.logs();
    }

    public static List<BlockPos> decoratorLeaves(TreeDecorator.Context context) {
        return context.leaves();
    }

    /** The decorations set: adding a position hands the block placed there to the context (the tree's decoration setter). */
    public static Set<BlockPos> decorations(TreeDecorator.Context context) {
        return new Recording(context.level(), context::setBlock);
    }

    public static BoundingBox decoratorBox(TreeDecorator.Context context) {
        BlockPos first = context.logs().isEmpty() ? BlockPos.ZERO : context.logs().get(0);
        return new BoundingBox(first);
    }

    // ------------------------------------------------------------------ 1.16 part -> game (call arguments)

    /** 1.16 passed a writable simulated level where 1.17 passes a reader (the same object). */
    public static LevelSimulatedReader reader(LevelSimulatedRW level) {
        return level;
    }

    /** The setter of a 1.16 call: writes the block as the game's tree does, adds the position to the 1.16 set and grows the box. */
    public static BiConsumer<BlockPos, BlockState> setter(LevelSimulatedRW level, Set<BlockPos> set, BoundingBox box) {
        return (pos, state) -> setBlock(level, pos, state, set, box);
    }

    public static FoliagePlacer.FoliageSetter foliageSetter(LevelSimulatedRW level, Set<BlockPos> set, BoundingBox box) {
        return new FoliagePlacer.FoliageSetter() {
            @Override
            public void set(BlockPos pos, BlockState state) {
                setBlock(level, pos, state, set, box);
            }

            @Override
            public boolean isSet(BlockPos pos) {
                return set.contains(pos);
            }
        };
    }

    /** A 1.16 call of a decorator's {@code place(level, random, logs, leaves, decorations, box)}: 1.21.1's context of the same. */
    @SuppressWarnings("unchecked")
    public static TreeDecorator.Context context(WorldGenLevel level, Random random, List<?> logs, List<?> leaves, Set<BlockPos> decorations, BoundingBox box) {
        return new TreeDecorator.Context(level, setter(level, decorations, box), Random1182.source(random),
                new HashSet<>((List<BlockPos>) logs), new HashSet<>((List<BlockPos>) leaves), new HashSet<>());
    }

    // ------------------------------------------------------------------ 1.16's static helpers (their 1.16 bodies)

    /** 1.16 {@code TrunkPlacer.placeLog}: a trunk block where a tree may grow, recorded in the logs and the box. */
    public static boolean placeLog(LevelSimulatedRW level, Random random, BlockPos pos, Set<BlockPos> logs, BoundingBox box, TreeConfiguration config) {
        return Trees1182.placeLog(level, setter(level, logs, box), Random1182.source(random), pos, config);
    }

    /** 1.16 {@code TrunkPlacer.placeLogIfFree}: as {@link #placeLog} where the position is free or a log already. */
    public static void placeLogIfFree(LevelSimulatedRW level, Random random, BlockPos.MutableBlockPos pos, Set<BlockPos> logs, BoundingBox box,
            TreeConfiguration config) {
        if (Trees1182.isFree(level, pos)) placeLog(level, random, pos, logs, box, config);
    }

    /** 1.16 {@code TrunkPlacer.setBlock(level, pos, state, box)}: the block with its known shape, the box grown. */
    public static void setBlock(LevelWriter level, BlockPos pos, BlockState state, BoundingBox box) {
        level.setBlock(pos, state, 19);
        box.encapsulate(pos);
    }

    /** 1.16 {@code TrunkPlacer.setDirtAt(level, pos)}: dirt below the trunk where the ground is not plain dirt already (grass and mycelium become dirt; 1.16's {@code TreeFeature.setDirtAt}). */
    public static void setDirtAt(LevelSimulatedRW level, BlockPos pos) {
        if (!level.isStateAtPosition(pos, state -> net.minecraft.world.level.levelgen.feature.Feature.isDirt(state) && !state.is(Blocks.GRASS_BLOCK)
                && !state.is(Blocks.MYCELIUM))) {
            level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 19);
        }
    }

    /** 1.16 {@code TreeDecorator.setBlock(level, pos, state, decorations, box)}. */
    public static void decoratorSetBlock(TreeDecorator decorator, LevelWriter level, BlockPos pos, BlockState state, Set<BlockPos> set, BoundingBox box) {
        setBlock(level, pos, state, set, box);
    }

    /** 1.16 {@code TreeDecorator.placeVine(level, pos, side, decorations, box)}: a vine hanging on that side. */
    public static void placeVine(TreeDecorator decorator, LevelWriter level, BlockPos pos, BooleanProperty side, Set<BlockPos> set, BoundingBox box) {
        setBlock(level, pos, Blocks.VINE.defaultBlockState().setValue(side, true), set, box);
    }

    private static void setBlock(LevelWriter level, BlockPos pos, BlockState state, Set<BlockPos> set, BoundingBox box) {
        level.setBlock(pos, state, 19);
        set.add(pos.immutable());
        if (box != null) box.encapsulate(pos);
    }

    /** A set of positions that hands each new one, with the block now there, to a setter of the game's tree. */
    private static final class Recording extends HashSet<BlockPos> {
        private final LevelSimulatedReader level;
        private final BiConsumer<BlockPos, BlockState> sink;

        Recording(LevelSimulatedReader level, BiConsumer<BlockPos, BlockState> sink) {
            this.level = level;
            this.sink = sink;
        }

        @Override
        public boolean add(BlockPos pos) {
            BlockPos p = pos.immutable();
            if (!super.add(p)) return false;
            if (level instanceof BlockGetter getter) sink.accept(p, getter.getBlockState(p));
            return true;
        }
    }
}
