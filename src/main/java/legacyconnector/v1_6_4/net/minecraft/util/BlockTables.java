package legacyconnector.v1_6_4.net.minecraft.util;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import legacyconnector.v1_7_10.net.minecraft.block.Block;

/**
 * The numbers 1.4.7 to 1.6.4 kept in static arrays by block id, where 1.7.10 has a field in the block: {@code Block.lightOpacity}, {@code lightValue},
 * {@code opaqueCubeLookup}, {@code canBlockGrass}, {@code useNeighborBrightness}. The block's own field is what counts; the arrays are made when a mod first asks
 * for one, one set per id space, and show the blocks' values from then on:
 * <ul>
 * <li>a mod's store goes through {@link #store} (the loader's {@code NumberTables}), which hands the value to the block with that id;</li>
 * <li>the block tells of its setters ({@link Block#mcc$numbersChanged}), and {@link Ids} of the ids it gives, so a read is a plain array read.</li>
 * </ul>
 * What a mod stores for an id before it makes the block is taken as the original took it: Block's constructor wrote lightOpacity, opaqueCubeLookup and
 * canBlockGrass anew, and left lightValue and useNeighborBrightness alone.
 */
public final class BlockTables {
    private BlockTables() {}

    /** The arrays of one id space. They stay the same objects, a mod may keep one. */
    private static final class Tables {
        final int[] lightOpacity = new int[Ids.blockTableSize()];
        final int[] lightValue = new int[Ids.blockTableSize()];
        final boolean[] opaqueCube = new boolean[Ids.blockTableSize()];
        final boolean[] canBlockGrass = new boolean[Ids.blockTableSize()];
        final boolean[] neighborBrightness = new boolean[Ids.blockTableSize()];
        /** 1.4.7 only. Every block gets its neighbours told now, so nothing here asks it. */
        final boolean[] selfNotify = new boolean[Ids.blockTableSize()];

        /** The block's values at its id; those of an id without a block when null (Block's static initialiser: air alone has canBlockGrass). */
        void show(int id, Block block) {
            lightOpacity[id] = block == null ? 0 : block.mcc$lightOpacity();
            lightValue[id] = block == null ? 0 : block.mcc$lightValue();
            opaqueCube[id] = block != null && block.isFullBlock();
            canBlockGrass[id] = block == null ? id == 0 : block.getCanBlockGrass();
            neighborBrightness[id] = block != null && block.getUseNeighborBrightness();
        }
    }

    /** By version, replaced as a whole; written under {@link Ids}'s lock. */
    private static volatile Map<String, Tables> tables = Map.of();

    /** Light values set by a thread that draws, see {@link #store}. */
    private static final ThreadLocal<Map<Block, Integer>> DRAWN = ThreadLocal.withInitial(IdentityHashMap::new);

    /** Whether a store is for everyone: while the game loads, and later on the server's thread. */
    static volatile BooleanSupplier forAll = BlockTables::loadingOrServer;

    static boolean loadingOrServer() {
        if (!org.kylebeep.legacyconnector.core.LegacyLifecycle.loadingDone()) return true;
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread();
    }

    public static int[] lightOpacity(String version) {
        return of(version).lightOpacity;
    }

    public static int[] lightValue(String version) {
        return of(version).lightValue;
    }

    public static boolean[] opaqueCubeLookup(String version) {
        return of(version).opaqueCube;
    }

    public static boolean[] canBlockGrass(String version) {
        return of(version).canBlockGrass;
    }

    public static boolean[] useNeighborBrightness(String version) {
        return of(version).neighborBrightness;
    }

    public static boolean[] requiresSelfNotify(String version) {
        return of(version).selfNotify;
    }

    /** {@code version}: of the mod whose code asks, null when only the stack knows. */
    private static Tables of(String version) {
        String space = Ids.spaceFor(version);
        Tables t = tables.get(space);
        return t != null ? t : make(space);
    }

    private static Tables make(String space) {
        synchronized (Ids.class) {
            Tables t = tables.get(space);
            if (t != null) return t;
            t = new Tables();
            fill(space, t);
            var now = new HashMap<>(tables);
            now.put(space, t);
            tables = Map.copyOf(now);
            Block.mcc$numbersChanged = BlockTables::changed;
            return t;
        }
    }

    private static void fill(String space, Tables t) {
        Block[] blocks = Ids.blocksOf(space);
        for (int id = 0; id < t.lightOpacity.length; id++) t.show(id, id < blocks.length ? blocks[id] : null);
    }

    /** The id space got other ids (a world opened). Under {@link Ids}'s lock. */
    static void renumbered(String space) {
        Tables t = tables.get(space);
        if (t != null) fill(space, t);
    }

    /** {@code block} got this id; {@code fresh}: no other block had it, so what stands there is what a mod wrote for the block to come. Under {@link Ids}'s lock. */
    static void claimed(String space, int id, Block block, boolean fresh) {
        Tables t = tables.get(space);
        if (t == null || id >= t.lightOpacity.length) return;
        if (fresh && block.mcc$vanilla == null) {
            if (t.lightValue[id] != 0 && block.mcc$lightValue() == 0) block.mcc$lightValue(t.lightValue[id]);
            if (t.neighborBrightness[id]) block.mcc$useNeighborBrightness(true);
        }
        t.show(id, block);
    }

    /** The id is free again. Under {@link Ids}'s lock. */
    static void released(String space, int id) {
        Tables t = tables.get(space);
        if (t != null && id < t.lightOpacity.length) t.show(id, null);
    }

    /** A setter of the block ran. */
    private static void changed(Block block) {
        for (var e : tables.entrySet()) {
            int id = Ids.claimedIn(e.getKey(), block);
            if (id > 0 && id < e.getValue().lightOpacity.length) e.getValue().show(id, block);
        }
    }

    /** An array store of a mod's method that reads one of the tables: {@code array[index] = value} for any {@code int[]}, {@code boolean[]} or {@code byte[]}. */
    public static void store(Object array, int index, int value) {
        if (array instanceof int[] a) {
            for (var e : tables.entrySet()) {
                Tables t = e.getValue();
                if (a == t.lightOpacity) {
                    a[index] = value;
                    Block block = Ids.blockIn(e.getKey(), index);
                    if (block != null) block.mcc$lightOpacity(value);
                    return;
                }
                if (a == t.lightValue) {
                    Block block = Ids.blockIn(e.getKey(), index);
                    if (block != null && !forAll.getAsBoolean()) {
                        // A mod lights a part of a block by setting the block's number, drawing it and putting the number back. Chunks are drawn by
                        // several threads here: each sees its own number, and the block and the array keep theirs.
                        drawn(block, value);
                        return;
                    }
                    a[index] = value;
                    if (block != null) block.mcc$lightValue(value);
                    return;
                }
            }
            a[index] = value;
        } else if (array instanceof boolean[] a) {
            boolean on = (value & 1) != 0; // as the instruction does
            a[index] = on;
            for (var e : tables.entrySet()) {
                Tables t = e.getValue();
                if (a != t.opaqueCube && a != t.canBlockGrass && a != t.neighborBrightness) continue;
                Block block = Ids.blockIn(e.getKey(), index);
                if (block == null) return;
                if (a == t.opaqueCube) block.mcc$opaque(on);
                else if (a == t.canBlockGrass) block.mcc$canBlockGrass(on);
                else block.mcc$useNeighborBrightness(on);
                return;
            }
        } else {
            ((byte[]) array)[index] = (byte) value; // null: the NullPointerException of the instruction
        }
    }

    /**
     * A store in a block's constructor, which writes at the id it was given ({@code lightOpacity[id] = 0} after {@code super(id, material)}). The block has
     * another when that one was taken: the number is for this block, not for the one that has the id.
     */
    public static void store(Object array, int index, int value, Block self) {
        if (index == Ids.refusedId(self) && isTable(array)) index = Ids.claimedBlockId(self);
        store(array, index, value);
    }

    private static boolean isTable(Object array) {
        for (Tables t : tables.values()) {
            if (array == t.lightOpacity || array == t.lightValue || array == t.opaqueCube || array == t.canBlockGrass || array == t.neighborBrightness || array == t.selfNotify) return true;
        }
        return false;
    }

    private static void drawn(Block block, int value) {
        var mine = DRAWN.get();
        if (value == block.mcc$lightValue()) mine.remove(block);
        else mine.put(block, value);
        Block.mcc$drawnLight = BlockTables::drawnLight;
    }

    private static int drawnLight(Block block) {
        var mine = DRAWN.get();
        Integer value = mine.isEmpty() ? null : mine.get(block);
        return value != null ? value : block.mcc$lightValue();
    }

    /** With {@link Ids}'s tables. */
    static void forgetForTest() {
        tables = Map.of();
        DRAWN.remove();
        Block.mcc$numbersChanged = null;
        Block.mcc$drawnLight = null;
        forAll = BlockTables::loadingOrServer;
    }
}
