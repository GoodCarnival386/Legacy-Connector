package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacyMaterial1192;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.Materials1192;
import org.slf4j.Logger;

/** Forward stage A0 (1.15.2), blocks: members 1.16 moved from the block to its state or properties. */
public final class Blocks1152 {
    private static final Logger LOG = LogUtils.getLogger();

    private Blocks1152() {}

    /** 1.15's {@code block.getMaterial(state)} (1.16: the state's material). */
    public static LegacyMaterial1192 getMaterial(Block block, BlockState state) {
        return Materials1192.getMaterial(state);
    }

    /**
     * 1.15's {@code material.isAlwaysDestroyable()} (1.16 moved "needs the right tool" to the block's properties): false for the materials 1.15 built
     * with {@code requiresTool()} (stone, metal, heavy metal, snow blocks, cobweb).
     */
    public static boolean isAlwaysDestroyable(LegacyMaterial1192 material) {
        return material != LegacyMaterial1192.STONE && material != LegacyMaterial1192.METAL && material != LegacyMaterial1192.HEAVY_METAL
                && material != LegacyMaterial1192.SNOW && material != LegacyMaterial1192.TOP_SNOW && material != LegacyMaterial1192.WEB;
    }

    /** {@code block.getDestroySpeed(state, level, pos)} (1.16: the state's). */
    public static float getDestroySpeed(Block block, BlockState state, BlockGetter level, BlockPos pos) {
        return state.getDestroySpeed(level, pos);
    }

    // 1.15's own answers, for super calls of the overrides below (1.16 moved them into the block's properties)

    public static boolean isRedstoneConductor(Block block, BlockState state, BlockGetter level, BlockPos pos) {
        return Materials1192.getMaterial(state).isSolidBlocking() && state.isCollisionShapeFullBlock(level, pos) && !state.isSignalSource();
    }

    public static boolean isSuffocating(Block block, BlockState state, BlockGetter level, BlockPos pos) {
        return Materials1192.getMaterial(state).blocksMotion() && state.isCollisionShapeFullBlock(level, pos);
    }

    public static boolean isValidSpawn(Block block, BlockState state, BlockGetter level, BlockPos pos, EntityType<?> type) {
        return state.isFaceSturdy(level, pos, Direction.UP) && state.lightEmission < 14;
    }

    public static int getLightEmission(Block block, BlockState state) {
        return state.lightEmission;
    }

    /** The post hook of 1.15's {@code new LogBlock(topColor, properties)} ({@code RotatedPillarBlock} since 1.16): an upright log shows its top colour on maps. */
    public static void logTop(Object log, Object topColor) {
        if (!(topColor instanceof MapColor color)) return;
        for (BlockState state : ((Block) log).getStateDefinition().getPossibleStates()) {
            if (state.hasProperty(RotatedPillarBlock.AXIS) && state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y) state.mapColor = color;
        }
    }

    /**
     * What a 1.15 block answered by overriding a method that 1.16 made a block property: whether it conducts redstone, suffocates, lets mobs spawn, its
     * light and its hardness. The loader ({@code BlockOverrides1152Pass}) calls this at the end of the constructors of a class declaring such an override;
     * the block's states then ask the override. Light and hardness are numbers of the state in 1.21.1, read once here (a hardness depending on the
     * position keeps the answer it gives without a world).
     */
    public static void overrides(Object self) {
        Block block = (Block) self;
        MethodHandle conductor = find(block, "isRedstoneConductor", boolean.class, BlockState.class, BlockGetter.class, BlockPos.class);
        MethodHandle suffocating = find(block, "isSuffocating", boolean.class, BlockState.class, BlockGetter.class, BlockPos.class);
        MethodHandle light = find(block, "getLightEmission", int.class, BlockState.class);
        MethodHandle hardness = find(block, "getDestroySpeed", float.class, BlockState.class, BlockGetter.class, BlockPos.class);
        MethodHandle spawn = find(block, "isValidSpawn", boolean.class, BlockState.class, BlockGetter.class, BlockPos.class, EntityType.class);
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            if (conductor != null) state.isRedstoneConductor = (s, level, pos) -> ask(conductor, s, level, pos);
            if (suffocating != null) {
                state.isSuffocating = (s, level, pos) -> ask(suffocating, s, level, pos);
                state.isViewBlocking = state.isSuffocating;
            }
            try {
                if (light != null) state.lightEmission = (int) light.invoke(state);
                if (hardness != null) state.destroySpeed = (float) hardness.invoke(state, (BlockGetter) EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            } catch (Throwable t) {
                LOG.debug("1.15.2 block {}: light or hardness of {} needs a world, kept from its properties", block.getClass().getName(), state, t);
            }
        }
        if (spawn != null) {
            BlockBehaviour.StateArgumentPredicate<EntityType<?>> before = block.properties().isValidSpawn;   // the properties object may be shared by blocks
            block.properties().isValidSpawn = (s, level, pos, type) -> {
                if (s.getBlock() != block) return before.test(s, level, pos, type);
                try {
                    return (boolean) spawn.invoke(s, level, pos, type);
                } catch (Throwable t) {
                    throw Blocks1152.<RuntimeException>sneaky(t);
                }
            };
        }
    }

    private static boolean ask(MethodHandle override, BlockState state, BlockGetter level, BlockPos pos) {
        try {
            return (boolean) override.invoke(state, level, pos);
        } catch (Throwable t) {
            throw Blocks1152.<RuntimeException>sneaky(t);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> RuntimeException sneaky(Throwable t) throws T {
        throw (T) t;
    }

    /** The override a mod class of the block declares, bound to the block; null when no class below the game's declares it. */
    private static MethodHandle find(Block block, String name, Class<?> result, Class<?>... types) {
        for (Class<?> c = block.getClass(); c != null && !c.getName().startsWith("net.minecraft."); c = c.getSuperclass()) {
            try {
                Method m = c.getDeclaredMethod(name, types);
                if (m.getReturnType() != result || !m.trySetAccessible()) continue;
                return MethodHandles.lookup().unreflect(m).bindTo(block);
            } catch (NoSuchMethodException | IllegalAccessException e) {
                // the next class up
            }
        }
        return null;
    }

    /** The collision context 1.16 added to {@code state.getVisualShape(level, pos)}: nobody's. */
    public static net.minecraft.world.phys.shapes.CollisionContext noContext() {
        return net.minecraft.world.phys.shapes.CollisionContext.empty();
    }
}
