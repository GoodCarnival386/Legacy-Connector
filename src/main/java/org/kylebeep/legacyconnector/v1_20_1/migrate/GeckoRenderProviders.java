package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Calls of {@code RenderProvider}, by which GeckoLib 4's Fabric build for 1.20.1 found an item's renderers. GeckoLib 4.9 calls it {@code GeoRenderProvider}
 * (lib-classes.tsv) and answers null where the old one answered the game's own renderer or the armor model it was given.
 */
public final class GeckoRenderProviders {
    private static volatile Method itemRenderer, armorRenderer;

    private GeckoRenderProviders() {}

    public static BlockEntityWithoutLevelRenderer customRenderer(Object provider) {
        Method m = itemRenderer;
        if (m == null) itemRenderer = m = method(provider, "getGeoItemRenderer");
        Object own = call(m, provider);
        return own != null ? (BlockEntityWithoutLevelRenderer) own : Minecraft.getInstance().getItemRenderer().getBlockEntityRenderer();
    }

    public static HumanoidModel<?> humanoidArmorModel(Object provider, LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        Method m = armorRenderer;
        if (m == null) armorRenderer = m = method(provider, "getGeoArmorRenderer", LivingEntity.class, ItemStack.class, EquipmentSlot.class, HumanoidModel.class);
        Object own = call(m, provider, entity, stack, slot, original);
        return own != null ? (HumanoidModel<?>) own : original;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Model genericArmorModel(Object provider, LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        HumanoidModel<?> own = humanoidArmorModel(provider, entity, stack, slot, original);
        if (own != original) ((HumanoidModel) original).copyPropertiesTo(own);
        return own;
    }

    /** {@code GeoItem.makeRenderer(item)}, which a mod's item keeps in a field of its own; GeckoLib 4.9 keeps the provider in the item's animation cache. */
    public static Supplier<Object> makeRenderer(Object item) {
        return () -> call(method(item, "getRenderProvider"), item);
    }

    /** The method as a public GeckoLib interface declares it: the mod's own class need not be public, and may have one of that name with another result. */
    static Method method(Object target, String name, Class<?>... parameters) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            for (Class<?> i : c.getInterfaces()) {
                Method m = declared(i, name, parameters);
                if (m != null) return m;
            }
        }
        throw new IllegalStateException(target.getClass().getName() + " has no " + name + " of GeckoLib's");
    }

    private static Method declared(Class<?> type, String name, Class<?>... parameters) {
        if (type.getName().startsWith("software.bernie.geckolib.")) {
            try {
                return type.getDeclaredMethod(name, parameters);
            } catch (NoSuchMethodException e) {
                // one of the interfaces it extends
            }
        }
        for (Class<?> i : type.getInterfaces()) {
            Method m = declared(i, name, parameters);
            if (m != null) return m;
        }
        return null;
    }

    private static Object call(Method method, Object target, Object... arguments) {
        try {
            return method.invoke(target, arguments);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error r) throw r;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
