package org.kylepitcock.legacyconnector.v1_17_1.migrate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.ticks.LevelChunkTicks;
import net.minecraft.world.ticks.LevelTicks;
import net.minecraft.world.ticks.TickPriority;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Minecraft 1.16's and 1.17's {@code ServerTickList}: the scheduled block or fluid ticks of a server level ({@code serverLevel.getBlockTicks()},
 * {@code getLiquidTicks()}). 1.18 replaced it by {@link LevelTicks} with one {@link LevelChunkTicks} per chunk; forward stage A2 renames the class
 * here and {@link Ticks1171} answers the getters with this view of the host's ticks. Scheduling goes through the level, so the delay counts from
 * the level's time as it did in 1.16.
 */
public class ServerTickList1171<T> implements TickList1171<T> {
    private final ServerLevel level;
    private final boolean fluids;

    public ServerTickList1171(ServerLevel level, boolean fluids) {
        this.level = level;
        this.fluids = fluids;
    }

    @SuppressWarnings("unchecked")
    private LevelTicks<T> ticks() {
        return (LevelTicks<T>) (fluids ? level.getFluidTicks() : level.getBlockTicks());
    }

    @SuppressWarnings("unchecked")
    private LevelChunkTicks<T> chunkTicks(LevelChunk chunk) {
        return (LevelChunkTicks<T>) (Object) (fluids ? chunk.getFluidTicks() : chunk.getBlockTicks());
    }

    @Override
    public boolean hasScheduledTick(BlockPos pos, T type) {
        return ticks().hasScheduledTick(pos, type);
    }

    @Override
    public void scheduleTick(BlockPos pos, T type, int delay, TickPriority priority) {
        if (fluids) level.scheduleTick(pos, (Fluid) type, delay, priority);
        else level.scheduleTick(pos, (Block) type, delay, priority);
    }

    @Override
    public boolean willTickThisTick(BlockPos pos, T type) {
        return ticks().willTickThisTick(pos, type);
    }

    @Override
    public int size() {
        return ticks().count();
    }

    /** {@code tick()}: the level ticks its own lists since 1.18. */
    public void tick() {
    }

    /**
     * {@code fetchTicksInChunk(pos, remove, includeRunning)}: the ticks scheduled in a loaded chunk (none for a chunk that is not loaded); with
     * {@code remove} they are taken out of the level. Ticks already taken for this game tick are no longer in the chunk, so {@code includeRunning}
     * changes nothing.
     */
    public List<TickNextTickData1171<T>> fetchTicksInChunk(ChunkPos pos, boolean remove, boolean includeRunning) {
        List<TickNextTickData1171<T>> out = new ArrayList<>();
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
        if (chunk == null) return out;
        LevelChunkTicks<T> ticks = chunkTicks(chunk);
        ticks.getAll().forEach(t -> out.add(TickNextTickData1171.of(t)));
        if (remove) ticks.removeIf(t -> true);
        return out;
    }

    /** {@code fetchTicksInArea(box, remove, includeRunning)}: the ticks of the loaded chunks inside the box. */
    public List<TickNextTickData1171<T>> fetchTicksInArea(BoundingBox box, boolean remove, boolean includeRunning) {
        List<TickNextTickData1171<T>> out = new ArrayList<>();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                LevelChunkTicks<T> ticks = chunkTicks(chunk);
                ticks.getAll().filter(t -> box.isInside(t.pos())).forEach(t -> out.add(TickNextTickData1171.of(t)));
                if (remove) ticks.removeIf(t -> box.isInside(t.pos()));
            }
        }
        return out;
    }

    /** {@code copy(box, offset)}: schedules the box's ticks again moved by the offset. */
    public void copy(BoundingBox box, BlockPos offset) {
        ticks().copyArea(box, offset);
    }

    /** Schedules a tick taken from another list (the due time it carries counts from now, as 1.16's {@code TickNextTickData} did when re-added). */
    public void add(TickNextTickData1171<T> data) {
        long delay = Math.max(0L, data.triggerTick - level.getGameTime());
        scheduleTick(data.pos, data.getType(), (int) Math.min(Integer.MAX_VALUE, delay), data.priority);
    }

    /** Takes one scheduled tick (position and block or fluid) out of its loaded chunk; false when none was scheduled there. */
    boolean unschedule(TickNextTickData1171<?> data) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(data.pos.getX() >> 4, data.pos.getZ() >> 4);
        if (chunk == null) return false;
        LevelChunkTicks<T> ticks = chunkTicks(chunk);
        boolean[] removed = {false};
        ticks.removeIf(t -> {
            boolean match = t.pos().equals(data.pos) && t.type() == data.getType();
            if (match) removed[0] = true;
            return match;
        });
        return removed[0];
    }

    /** The ticks scheduled in the loaded chunks, in 1.16's order (due time, then priority). */
    Scheduled<T> scheduled() {
        Scheduled<T> out = new Scheduled<>(this::add, this::unschedule);
        for (net.minecraft.server.level.ChunkHolder holder : level.getChunkSource().chunkMap.getChunks()) {
            LevelChunk chunk = holder.getTickingChunk();
            if (chunk != null) chunkTicks(chunk).getAll().forEach(t -> out.fill(TickNextTickData1171.of(t)));
        }
        return out;
    }

    /** 1.16/1.17's {@code tickNextTickSet} field: every scheduled tick of the level ({@link Scheduled}). */
    public static <T> java.util.Set<TickNextTickData1171<T>> tickNextTickSet(ServerTickList1171<T> list) {
        return list.scheduled();
    }

    /** 1.16/1.17's {@code tickNextTickList} field: the same ticks sorted by due time. */
    public static <T> java.util.TreeSet<TickNextTickData1171<T>> tickNextTickList(ServerTickList1171<T> list) {
        return list.scheduled();
    }

    /**
     * 1.16's sets of scheduled ticks ({@code tickNextTickSet}, {@code tickNextTickList}), as 1.18+ answers them: a copy of the loaded chunks' ticks
     * taken when the field is read. Removing an entry (directly, through the iterator, {@code removeIf}, {@code clear}) unschedules that tick in the
     * level and adding one schedules it, as editing 1.16's sets did; the copy does not follow ticks scheduled or run after it was taken.
     */
    static final class Scheduled<T> extends java.util.TreeSet<TickNextTickData1171<T>> {
        private final transient java.util.function.Consumer<TickNextTickData1171<T>> schedule;
        private final transient java.util.function.Predicate<TickNextTickData1171<?>> unschedule;

        Scheduled(java.util.function.Consumer<TickNextTickData1171<T>> schedule, java.util.function.Predicate<TickNextTickData1171<?>> unschedule) {
            super(java.util.Comparator.<TickNextTickData1171<T>>comparingLong(d -> d.triggerTick)
                    .thenComparing(d -> d.priority)
                    .thenComparingLong(d -> d.pos.asLong())
                    .thenComparingInt(d -> System.identityHashCode(d.getType())));
            this.schedule = schedule;
            this.unschedule = unschedule;
        }

        void fill(TickNextTickData1171<T> data) {
            super.add(data);
        }

        @Override
        public boolean add(TickNextTickData1171<T> data) {
            if (data == null) throw new NullPointerException();
            schedule.accept(data);
            return super.add(data);
        }

        @Override
        public boolean remove(Object o) {
            boolean here = super.remove(o);
            boolean inLevel = o instanceof TickNextTickData1171<?> d && unschedule.test(d);
            return here || inLevel;
        }

        @Override
        public void clear() {
            for (TickNextTickData1171<T> d : java.util.List.copyOf(this)) unschedule.test(d);
            super.clear();
        }

        @Override
        public java.util.Iterator<TickNextTickData1171<T>> iterator() {
            java.util.Iterator<TickNextTickData1171<T>> it = super.iterator();
            return new java.util.Iterator<>() {
                private TickNextTickData1171<T> last;

                @Override
                public boolean hasNext() {
                    return it.hasNext();
                }

                @Override
                public TickNextTickData1171<T> next() {
                    return last = it.next();
                }

                @Override
                public void remove() {
                    it.remove();
                    unschedule.test(last);
                }
            };
        }
    }
}
