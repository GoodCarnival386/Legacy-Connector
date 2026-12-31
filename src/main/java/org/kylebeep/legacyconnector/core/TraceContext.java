package org.kylebeep.legacyconnector.core;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The collision context of one legacy {@code World.rayTraceBlocks}. The old game asked every block on the line for its {@code collisionRayTrace} and went on
 * when the answer was null; the modern clip asks for shapes. A block with a trace of its own answers here through {@link #ask}: "not met" is an empty shape
 * (the clip goes on to the next cell), a hit is a full one (the clip stops in this cell) and is kept, so the caller gets the block's own hit back.
 *
 * @param <H> the version's hit class
 */
public abstract class TraceContext<H> implements CollisionContext {
    private final Level level;
    private final Vec3 from, to;
    private Map<BlockPos, H> hits; // of this one trace, on one thread

    protected TraceContext(Level level, Vec3 from, Vec3 to) {
        this.level = level;
        this.from = from;
        this.to = to;
    }

    /** The shape that stands for the block's own answer; {@code trace} gets the line in the block's frame, starting where it enters the cell. */
    public final VoxelShape ask(BlockPos pos, BiFunction<Vec3, Vec3, H> trace) {
        // a block on a ship is stored in the ship's plot (see WorldPositions)
        Vec3 a = WorldPositions.toFrame(level, pos, from), b = WorldPositions.toFrame(level, pos, to);
        H hit = trace.apply(entry(pos, a, b), b);
        if (hit == null) return Shapes.empty();
        if (a != from && !a.equals(from)) moved(hit, level);
        if (hits == null) hits = new HashMap<>();
        hits.put(pos.immutable(), hit);
        return Shapes.block();
    }

    /** The hit was found in a ship's frame: its point is to be given where it shows in the world. */
    protected abstract void moved(H hit, Level level);

    /** The own hit of the block the clip stopped at, or null when that block has no trace of its own. */
    public final H at(BlockPos pos) {
        return hits == null ? null : hits.get(pos);
    }

    /** Where the line enters the cell, exactly on its face (the old walk set that coordinate to the face); its start when that lies in the cell. */
    public static Vec3 entry(BlockPos pos, Vec3 from, Vec3 to) {
        double[] a = {from.x, from.y, from.z}, d = {to.x - from.x, to.y - from.y, to.z - from.z};
        int[] cell = {pos.getX(), pos.getY(), pos.getZ()};
        int axis = -1;
        double at = 0, face = 0;
        for (int i = 0; i < 3; i++) {
            if (a[i] >= cell[i] && a[i] <= cell[i] + 1 || d[i] == 0) continue;
            double side = d[i] > 0 ? cell[i] : cell[i] + 1, t = (side - a[i]) / d[i];
            if (t < 0 || t > 1 || axis >= 0 && t <= at) continue;
            axis = i;
            at = t;
            face = side;
        }
        if (axis < 0) return from;
        for (int i = 0; i < 3; i++) a[i] = i == axis ? face : a[i] + d[i] * at;
        return new Vec3(a[0], a[1], a[2]);
    }

    @Override
    public boolean isDescending() {
        return CollisionContext.empty().isDescending();
    }

    @Override
    public boolean isAbove(VoxelShape shape, BlockPos pos, boolean canAscend) {
        return CollisionContext.empty().isAbove(shape, pos, canAscend);
    }

    @Override
    public boolean isHoldingItem(Item item) {
        return false;
    }

    @Override
    public boolean canStandOnFluid(FluidState above, FluidState below) {
        return false;
    }
}
