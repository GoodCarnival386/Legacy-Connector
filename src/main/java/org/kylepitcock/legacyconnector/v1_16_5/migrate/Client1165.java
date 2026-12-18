package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.concurrent.Callable;
import java.util.function.Supplier;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client side of forward stage A1 (1.16.5): the item renderers Forge 1.16 mods gave with their item properties ({@link Isters1165}). */
public final class Client1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector");

    private Client1165() {}

    public static void install(IEventBus modBus) {
        org.kylepitcock.legacyconnector.v1_16_5.client.Tooltips1165.activate();
        org.kylepitcock.legacyconnector.v1_16_5.client.ClientEvents1165.install();
        modBus.addListener(Client1165::registerExtensions);
        // mod blocks' own particle and fog hooks (Forge 36 Block methods that moved to the client extensions)
        modBus.addListener(org.kylepitcock.legacyconnector.v1_16_5.client.BlockExtensions1165::register);
        // layers mods added to the player renderers before the game built any (getSkinMap() in a setup event)
        modBus.addListener(org.kylepitcock.legacyconnector.v1_20_1.migrate.PendingSkinRenderersClient::addLayers);
        // the mods' own skull types: a model and a skin each (Forge 36 had no registration for either)
        modBus.addListener(org.kylepitcock.legacyconnector.v1_16_5.client.Skulls1165::createSkullModels);
    }

    private static void registerExtensions(RegisterClientExtensionsEvent e) {
        java.util.Map<Item, Supplier<Callable<?>>> isters = Isters1165.items();
        java.util.Set<Item> items = new java.util.LinkedHashSet<>(isters.keySet());
        java.util.Map<Item, java.lang.reflect.Method> armorModels = armorModels();
        items.addAll(armorModels.keySet());
        for (Item item : items) {
            Supplier<Callable<?>> ister = isters.get(item);
            java.lang.reflect.Method armorModel = armorModels.get(item);
            try {
                e.registerItem(new IClientItemExtensions() {
                    private BlockEntityWithoutLevelRenderer renderer;
                    private boolean armorFailed;

                    @Override
                    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                        if (renderer == null && ister != null) renderer = make(ister);
                        return renderer != null ? renderer : IClientItemExtensions.super.getCustomRenderer();
                    }

                    @Override
                    public net.minecraft.client.model.HumanoidModel<?> getHumanoidArmorModel(net.minecraft.world.entity.LivingEntity entity,
                            net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot, net.minecraft.client.model.HumanoidModel<?> original) {
                        if (armorModel != null && !armorFailed) {
                            try {
                                Object model = armorModel.invoke(item, entity, stack, slot, original);
                                if (model instanceof net.minecraft.client.model.HumanoidModel<?> own) return own;
                            } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
                                // once per item: the vanilla model from here on (this is asked every frame)
                                armorFailed = true;
                                Throwable cause = ex instanceof java.lang.reflect.InvocationTargetException ite && ite.getCause() != null ? ite.getCause() : ex;
                                LOG.warn("The armor model of {} failed, the vanilla model is drawn: {}", item, cause.toString(), cause);
                            }
                        }
                        return IClientItemExtensions.super.getHumanoidArmorModel(entity, stack, slot, original);
                    }
                }, item);
            } catch (RuntimeException ex) {
                LOG.warn("Could not register the client extensions of {}: {}", item, ex.toString());
            }
        }
    }

    /**
     * The items of Forge 1.16.5 mods that override Forge 36's {@code Item.getArmorModel(entity, stack, slot, default)} (gone since Forge 37, where it moved to
     * the item's render properties; NeoForge asks {@code IClientItemExtensions.getHumanoidArmorModel}). Without it a mod's armor texture, laid out for its own
     * model, was drawn on the vanilla one.
     */
    private static java.util.Map<Item, java.lang.reflect.Method> armorModels() {
        java.util.Map<Item, java.lang.reflect.Method> out = new java.util.LinkedHashMap<>();
        for (Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
            if (!"1.16.5".equals(org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.sourceVersion(id.getNamespace()))) continue;
            try {
                java.lang.reflect.Method m = item.getClass().getMethod("getArmorModel", net.minecraft.world.entity.LivingEntity.class,
                        net.minecraft.world.item.ItemStack.class, net.minecraft.world.entity.EquipmentSlot.class, net.minecraft.client.model.HumanoidModel.class);
                String owner = m.getDeclaringClass().getName();
                if (owner.startsWith("net.minecraft.") || owner.startsWith("net.neoforged.") || owner.startsWith("org.kylepitcock.") || owner.startsWith("legacyconnector.")) continue;
                m.setAccessible(true);
                out.put(item, m);
            } catch (NoSuchMethodException | RuntimeException | LinkageError ignored) {
                // no armor model of its own
            }
        }
        return out;
    }

    private static BlockEntityWithoutLevelRenderer make(Supplier<Callable<?>> ister) {
        try {
            return (BlockEntityWithoutLevelRenderer) ister.get().call();
        } catch (Exception ex) {
            LOG.warn("A legacy item renderer could not be made: {}", ex.toString());
            return null;
        }
    }

    /** Forge 36 {@code Item.getItemStackTileEntityRenderer()}: the item's renderer (the vanilla one when it has none of its own). */
    public static BlockEntityWithoutLevelRenderer getItemStackTileEntityRenderer(Item item) {
        return IClientItemExtensions.of(item).getCustomRenderer();
    }
}
