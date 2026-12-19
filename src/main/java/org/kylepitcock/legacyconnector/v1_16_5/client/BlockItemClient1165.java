package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Client halves of the 1.16 block and item members that {@code BlockItem1165} forwards (forward stage A1):
 * the skull profile session service and Forge 36's {@code IForgeEffect.renderInventoryEffect}.
 */
public final class BlockItemClient1165 {
    private BlockItemClient1165() {}

    private static final String RENDER_DESC = "(Lnet/minecraft/world/effect/MobEffectInstance;"
            + "Lnet/minecraft/client/gui/screens/inventory/EffectRenderingInventoryScreen;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V";
    private static final Map<Class<?>, Method> RENDERERS = new ConcurrentHashMap<>();
    private static final Method NONE;

    static {
        try {
            NONE = Object.class.getMethod("hashCode");
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    /** {@code SkullTileEntity.sessionService} on a client: the game's own session service. */
    public static MinecraftSessionService sessionService() {
        Minecraft mc = Minecraft.getInstance();
        return mc == null ? null : mc.getMinecraftSessionService();
    }

    /**
     * {@code effect.renderInventoryEffect(instance, screen, pose, x, y, z)}: Forge's default does nothing; an effect class
     * of a mod that declares the method runs its own.
     */
    public static void renderInventoryEffect(MobEffect effect, MobEffectInstance instance,
            EffectRenderingInventoryScreen<?> screen, PoseStack pose, int x, int y, float z) {
        if (effect == null) return;
        Method m = RENDERERS.computeIfAbsent(effect.getClass(), BlockItemClient1165::findRenderer);
        if (m == NONE) return;
        try {
            m.invoke(effect, instance, screen, pose, x, y, z);
        } catch (ReflectiveOperationException | RuntimeException e) {
            RENDERERS.put(effect.getClass(), NONE);
        }
    }

    /** {@code super.renderInventoryEffect(...)} of an effect's override: Forge 36's default draws nothing. */
    public static void renderInventoryEffectDefault(MobEffect effect, MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen,
            PoseStack pose, int x, int y, float z) {
    }

    /** {@code instance.renderInventoryEffect(screen, pose, x, y, z)}: asks the instance's effect, as Forge 36 did. */
    public static void renderInventoryEffect(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen,
            PoseStack pose, int x, int y, float z) {
        if (instance == null) return;
        renderInventoryEffect(instance.getEffect().value(), instance, screen, pose, x, y, z);
    }

    private static Method findRenderer(Class<?> type) {
        for (Class<?> c = type; c != null && c != MobEffect.class && c != Object.class; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (!m.getName().equals("renderInventoryEffect") || m.getParameterCount() != 6) continue;
                if (!RENDER_DESC.equals(descriptor(m))) continue;
                try {
                    m.setAccessible(true);
                    return m;
                } catch (RuntimeException e) {
                    return NONE;
                }
            }
        }
        return NONE;
    }

    private static String descriptor(Method m) {
        StringBuilder sb = new StringBuilder("(");
        for (Class<?> p : m.getParameterTypes()) sb.append(p.descriptorString());
        return sb.append(')').append(m.getReturnType().descriptorString()).toString();
    }
}
