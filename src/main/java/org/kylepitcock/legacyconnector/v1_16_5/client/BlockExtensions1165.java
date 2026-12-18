package org.kylepitcock.legacyconnector.v1_16_5.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Vector3d;
import org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A 1.16.5 mod block's overrides of Forge 36's client hooks ({@code addHitEffects}, {@code addDestroyEffects}, {@code getFogColor}). Forge 37 moved them
 * to the block's client extensions, so NeoForge never calls the override; each such block gets client extensions that do (as the item renderers and armor
 * models of {@code Client1165}). A super call inside the override reaches the extensions again ({@link BlockEffects1165}) and gets Forge 36's default.
 */
public final class BlockExtensions1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector");

    private BlockExtensions1165() {}

    private static final MethodType HIT = MethodType.methodType(boolean.class, BlockState.class, Level.class, HitResult.class, ParticleEngine.class);
    private static final MethodType DESTROY = MethodType.methodType(boolean.class, BlockState.class, Level.class, BlockPos.class, ParticleEngine.class);
    private static final MethodType FOG = MethodType.methodType(Vec3.class, BlockState.class, LevelReader.class, BlockPos.class, Entity.class, Vec3.class,
            float.class);

    /** The override being run on this thread: its own super call answers Forge 36's default instead of running it again. */
    private static final ThreadLocal<Boolean> IN_OVERRIDE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public static void register(RegisterClientExtensionsEvent e) {
        int n = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!"1.16.5".equals(Forge1201Runtime.sourceVersion(id.getNamespace()))) continue;
            MethodHandle hit = declared(block.getClass(), "addHitEffects", HIT);
            MethodHandle destroy = declared(block.getClass(), "addDestroyEffects", DESTROY);
            MethodHandle fog = declared(block.getClass(), "getFogColor", FOG);
            if (hit == null && destroy == null && fog == null) continue;
            try {
                e.registerBlock(new Extensions(block, hit, destroy, fog), block);
                n++;
            } catch (RuntimeException ex) {
                LOG.warn("Could not register the client extensions of {}: {}", id, ex.toString());
            }
        }
        if (n > 0) LOG.info("1.16.5 blocks with their own particle or fog hooks: {}", n);
    }

    private record Extensions(Block block, MethodHandle hit, MethodHandle destroy, MethodHandle fog) implements IClientBlockExtensions {
        @Override
        public boolean addHitEffects(BlockState state, Level level, HitResult target, ParticleEngine manager) {
            if (hit == null || IN_OVERRIDE.get()) return false;
            Object r = call(hit, state, level, target, manager);
            return r instanceof Boolean b && b;
        }

        @Override
        public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine manager) {
            if (destroy == null || IN_OVERRIDE.get()) return false;
            Object r = call(destroy, state, level, pos, manager);
            return r instanceof Boolean b && b;
        }

        @Override
        public Vector3d getFogColor(BlockState state, LevelReader level, BlockPos pos, Entity entity, Vector3d originalColor, float partialTick) {
            if (fog == null || IN_OVERRIDE.get()) return originalColor;
            Object r = call(fog, state, level, pos, entity, new Vec3(originalColor.x, originalColor.y, originalColor.z), partialTick);
            return r instanceof Vec3 c ? new Vector3d(c.x, c.y, c.z) : originalColor;
        }

        private Object call(MethodHandle handle, Object... args) {
            IN_OVERRIDE.set(Boolean.TRUE);
            try {
                Object[] all = new Object[args.length + 1];
                all[0] = block;
                System.arraycopy(args, 0, all, 1, args.length);
                return handle.invokeWithArguments(all);
            } catch (RuntimeException | Error ex) {
                throw ex;
            } catch (Throwable t) {
                throw new IllegalStateException(t);
            } finally {
                IN_OVERRIDE.set(Boolean.FALSE);
            }
        }
    }

    /** The 1.16 method a mod block class declares (on the class or a mod superclass, never a Minecraft one); null when none does. */
    private static MethodHandle declared(Class<?> c, String name, MethodType type) {
        for (Class<?> k = c; k != null && k != Object.class && !k.getName().startsWith("net.minecraft."); k = k.getSuperclass()) {
            try {
                java.lang.reflect.Method m = k.getDeclaredMethod(name, type.parameterArray());
                if (m.getReturnType() != type.returnType() || java.lang.reflect.Modifier.isStatic(m.getModifiers())
                        || java.lang.reflect.Modifier.isAbstract(m.getModifiers())) continue;
                m.setAccessible(true);
                return MethodHandles.lookup().unreflect(m);
            } catch (NoSuchMethodException ignored) {
                // not on this class
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                return null;
            }
        }
        return null;
    }
}
