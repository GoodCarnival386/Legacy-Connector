package org.kylebeep.legacyconnector.core;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The collision of a block among whose boxes are some of a mod's own class: a turned box, a slope. The old games asked each box how far an entity may go
 * ({@code calculateXOffset} and its like), so such a box stops it at its own surface. Everywhere else the shape is that of the boxes' bounds;
 * a block with a ray trace of its own is asked for a click too ({@link #clicked}).
 */
public final class OwnBoxShape extends VoxelShape {
    /** The block's boxes, asked one after the other: how far a box in the world may move. */
    public interface Boxes {
        double stop(Direction.Axis axis, AABB other, double by);
    }

    /** The block's own ray trace: what a line in the world meets, null for nothing. */
    public interface Trace {
        BlockHitResult meet(Vec3 from, Vec3 to, BlockPos pos);
    }

    /** One is there: from then on a step up looks for them. */
    private static volatile boolean made;

    private final VoxelShape bounds;
    private final Boxes boxes;
    /** Asked instead of the bounds when a line is traced; null: the bounds. */
    private final Trace trace;
    /** Where this shape lies, seen from its place in the world. */
    private final double x, y, z;

    private OwnBoxShape(VoxelShape bounds, Boxes boxes, Trace trace, double x, double y, double z) {
        super(bounds.shape);
        this.bounds = bounds;
        this.boxes = boxes;
        this.trace = trace;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /** {@code bounds}: the boxes' extents, relative to the block. */
    public static VoxelShape of(VoxelShape bounds, BlockPos pos, Boxes boxes) {
        if (bounds.isEmpty()) return bounds;
        made = true;
        return new OwnBoxShape(bounds, boxes, null, -pos.getX(), -pos.getY(), -pos.getZ());
    }

    /** The same shape for a look at the block: a line goes past the empty half of a slope and meets its slanted face, as the block's own trace says. */
    public OwnBoxShape clicked(Trace trace) {
        return new OwnBoxShape(bounds, boxes, trace, x, y, z);
    }

    /** What a line meets of the boxes' bounds. */
    public BlockHitResult clipBounds(Vec3 from, Vec3 to, BlockPos pos) {
        return bounds.clip(from, to, pos);
    }

    @Override
    public BlockHitResult clip(Vec3 from, Vec3 to, BlockPos pos) {
        return trace == null ? super.clip(from, to, pos) : trace.meet(from, to, pos);
    }

    /** Whether a box of this class has a rule of its own for one of the three axes; {@code methods} are the old class's names of them. */
    public static boolean hasRules(Class<?> box, Class<?> plain, String... methods) {
        if (box == plain) return false;
        try {
            for (String method : methods) if (box.getMethod(method, plain, double.class).getDeclaringClass() != plain) return true;
        } catch (NoSuchMethodException | LinkageError e) {
            // a class that cannot be looked at: its bounds count
        }
        return false;
    }

    @Override
    public DoubleList getCoords(Direction.Axis axis) {
        return bounds.getCoords(axis);
    }

    @Override
    public VoxelShape move(double dx, double dy, double dz) {
        return new OwnBoxShape(bounds.move(dx, dy, dz), boxes, null, x + dx, y + dy, z + dz);
    }

    @Override
    public double collide(Direction.Axis axis, AABB other, double by) {
        return Math.abs(by) < 1.0E-7 ? 0.0 : boxes.stop(axis, other.move(-x, -y, -z), by);
    }

    /**
     * How far an entity comes, with 1.12.2's step up beside such a block. The game steps to the edges of the shapes, which a slope does not have; the old
     * one went up by the whole step and came down again onto what is there. {@code reached} is the game's answer.
     */
    public static Vec3 stepped(Entity entity, Vec3 by, Vec3 reached) {
        if (!made || entity.maxUpStep() <= 0.0F || reached.x == by.x && reached.z == by.z && reached.y <= Math.max(by.y, 0.0)) return reached;
        AABB from = entity.getBoundingBox();
        Level level = entity.level();
        AABB area = from.expandTowards(by.x, entity.maxUpStep(), by.z);
        List<VoxelShape> shapes = new ArrayList<>(level.getEntityCollisions(entity, area));
        boolean own = false;
        for (VoxelShape shape : level.getBlockCollisions(entity, area)) {
            own |= shape instanceof OwnBoxShape;
            shapes.add(shape);
        }
        if (!own) return reached;
        var border = level.getWorldBorder();
        if (border.isInsideCloseToBorder(entity, area)) shapes.add(border.getCollisionShape());
        Vec3 plain = Entity.collideBoundingBox(entity, by, from, level, level.getEntityCollisions(entity, from.expandTowards(by)));
        boolean landed = plain.y != by.y && by.y < 0.0;
        return landed || entity.onGround() ? stepped(from, by, plain, entity.maxUpStep(), shapes) : plain;
    }

    /** The second half of 1.12.2's {@code Entity.move}: two ways up, the one that leads further, then down again; or {@code plain} when neither does. */
    static Vec3 stepped(AABB from, Vec3 by, Vec3 plain, double step, List<VoxelShape> shapes) {
        if (plain.x == by.x && plain.z == by.z) return plain;
        Vec3 up = up(from, from.expandTowards(by.x, 0.0, by.z), by, step, shapes), straight = up(from, from, by, step, shapes);
        if (up.horizontalDistanceSqr() <= straight.horizontalDistanceSqr()) up = straight;
        if (plain.horizontalDistanceSqr() >= up.horizontalDistanceSqr()) return plain;
        return up.add(0.0, Shapes.collide(Direction.Axis.Y, from.move(up), shapes, -up.y), 0.0);
    }

    private static Vec3 up(AABB from, AABB head, Vec3 by, double step, List<VoxelShape> shapes) {
        double y = Shapes.collide(Direction.Axis.Y, head, shapes, step);
        AABB at = from.move(0.0, y, 0.0);
        double x = Shapes.collide(Direction.Axis.X, at, shapes, by.x);
        return new Vec3(x, y, Shapes.collide(Direction.Axis.Z, at.move(x, 0.0, 0.0), shapes, by.z));
    }
}
