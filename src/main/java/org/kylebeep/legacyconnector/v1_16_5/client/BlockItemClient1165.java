package org.kylebeep.legacyconnector.v1_16_5.client;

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
 * the skull profile session service and {@code IForgeEffect.renderInventoryEffect} and {@code renderHUDEffect} of Forge 25 (1.13.2) to 36.
 */
public final class BlockItemClient1165 {
    private BlockItemClient1165() {}

    /**
     * In a class of its own: a mod may call this helper before the mixins are ready, and the screen's class must not be loaded then.
     * What the second parameter of the two methods is after translation. {@code renderHUDEffect} took an {@code AbstractGui} (1.13's {@code Gui}), which became
     * 1.19.2's {@code GuiComponent}: declared types widen to {@code Object} ({@code forward/1.19.2/mc-widened.tsv}; calls on it take the receiver first), or
     * {@code LegacyGuiComponent} where it is kept. {@code renderInventoryEffect} took the screen since Forge 28 and a {@code Gui} in Forge 25.
     */
    private static final class Guis {
        static final java.util.Set<Class<?>> ALL = java.util.Set.of(Object.class, EffectRenderingInventoryScreen.class,
                org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyGuiComponent.class);
    }

    private static final Map<Class<?>, Method> RENDERERS = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> HUD_RENDERERS = new ConcurrentHashMap<>();
    /** The 1.16 {@code AbstractGui} for an override that kept the {@code LegacyGuiComponent} type (its blit calls go to the current GuiGraphics). */
    private static final org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyGuiComponent HUD =
            new org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyGuiComponent() {};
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
            draw(m, effect, instance, screen, pose, x, y, z);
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

    /** Whether the effect's class overrides Forge 36's {@code renderInventoryEffect} (its client extensions must then call it). */
    public static boolean drawsInventory(MobEffect effect) {
        return effect != null && RENDERERS.computeIfAbsent(effect.getClass(), BlockItemClient1165::findRenderer) != NONE;
    }

    /** Whether the effect's class overrides Forge 36's {@code renderHUDEffect}. */
    public static boolean drawsHud(MobEffect effect) {
        return effect != null && HUD_RENDERERS.computeIfAbsent(effect.getClass(), BlockItemClient1165::findHudRenderer) != NONE;
    }

    /**
     * Forge 36's HUD call {@code effectinstance.renderHUDEffect(this, mStack, x, y, blitOffset, alpha)}: the mod draws at the effect's background
     * position with the icon's alpha, handed the in-game GUI as Forge 36 handed {@code this} ({@code IngameGui}).
     */
    public static void renderHUDEffect(MobEffectInstance instance, Object gui, PoseStack pose, int x, int y, float z, float alpha) {
        if (instance == null) return;
        MobEffect effect = instance.getEffect().value();
        Method m = HUD_RENDERERS.computeIfAbsent(effect.getClass(), BlockItemClient1165::findHudRenderer);
        if (m == NONE) return;
        try {
            draw(m, effect, instance, gui, pose, x, y, z, alpha);
        } catch (ReflectiveOperationException | RuntimeException e) {
            HUD_RENDERERS.put(effect.getClass(), NONE);
        }
    }

    private static Method findHudRenderer(Class<?> type) {
        return find(type, "renderHUDEffect", int.class, int.class, float.class, float.class);
    }

    private static Method findRenderer(Class<?> type) {
        return find(type, "renderInventoryEffect", int.class, int.class, float.class);
    }

    /** Forge 25, 28 and 31 passed no matrix: the mod's own calls draw into the graphics {@code pose} belongs to (the current one). */
    private static void draw(Method m, MobEffect effect, MobEffectInstance instance, Object gui, PoseStack pose, Object... position)
            throws ReflectiveOperationException {
        java.util.List<Object> args = new java.util.ArrayList<>();
        args.add(instance);
        Class<?> type = m.getParameterTypes()[1];
        args.add(type.isInstance(gui) || !type.isInstance(HUD) ? gui : HUD);
        if (m.getParameterTypes()[2] == PoseStack.class) args.add(pose);
        args.addAll(java.util.Arrays.asList(position));
        m.invoke(effect, args.toArray());
    }

    /** {@code (MobEffectInstance, a gui, position...)}, with a {@code PoseStack} before the position since Forge 36. */
    static boolean draws(Method m, Class<?>... position) {
        Class<?>[] p = m.getParameterTypes();
        if (m.getReturnType() != void.class || p.length < 3 || p[0] != MobEffectInstance.class || !Guis.ALL.contains(p[1])) return false;
        return java.util.Arrays.equals(java.util.Arrays.copyOfRange(p, p[2] == PoseStack.class ? 3 : 2, p.length), position);
    }

    private static Method find(Class<?> type, String name, Class<?>... position) {
        for (Class<?> c = type; c != null && c != MobEffect.class && c != Object.class; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (!m.getName().equals(name) || m.isSynthetic() || !draws(m, position)) continue;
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
}
