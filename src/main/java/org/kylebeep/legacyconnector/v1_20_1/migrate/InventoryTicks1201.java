package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge's {@code IForgeItem.onInventoryTick(stack, level, player, slot, selected)}: asked every tick for every stack a player carries, beside the game's
 * {@code inventoryTick}, with the slot counted over the whole inventory. 1.21.1 has no such method, so a hosted item's override is found by its signature
 * and called from the player tick, also when the class overrides {@code inventoryTick} too.
 */
public final class InventoryTicks1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Items");
    private static final AtomicInteger FAILURES = new AtomicInteger();

    private static final ClassValue<Optional<Method>> OVERRIDE = new ClassValue<>() {
        @Override
        protected Optional<Method> computeValue(Class<?> type) {
            return Optional.ofNullable(ShareTags1201.hosted(type, void.class, "onInventoryTick", ItemStack.class, Level.class, Player.class, int.class, int.class));
        }
    };

    private static final ClassValue<Optional<Method>> ARMOR_TICK = new ClassValue<>() {
        @Override
        protected Optional<Method> computeValue(Class<?> type) {
            return Optional.ofNullable(ShareTags1201.hosted(type, void.class, "onArmorTick", ItemStack.class, Level.class, Player.class));
        }
    };

    private InventoryTicks1201() {}

    public static void tick(Player player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()) onInventoryTick(stack.getItem(), stack, player.level(), player, slot, inventory.selected);
        }
    }

    /** {@code item.onInventoryTick(...)}: the item's own, else nothing. */
    public static void onInventoryTick(Item item, ItemStack stack, Level level, Player player, int slot, int selected) {
        Method own = OVERRIDE.get(item.getClass()).orElse(null);
        if (own != null) call(own, item, stack, level, player, slot, selected);
    }

    /** {@code item.onArmorTick(...)} called by a mod: the item's own, else nothing (Forge's default). */
    static void onArmorTick(Item item, ItemStack stack, Level level, Player player) {
        Method own = ARMOR_TICK.get(item.getClass()).orElse(null);
        if (own != null) call(own, item, stack, level, player);
    }

    private static void call(Method own, Item item, Object... args) {
        try {
            own.invoke(item, args);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Throwable cause = e instanceof java.lang.reflect.InvocationTargetException && e.getCause() != null ? e.getCause() : e;
            if (FAILURES.getAndIncrement() < 5) LOG.warn("{} of {} failed: {}", own.getName(), item.getClass().getName(), cause.toString());
        }
    }

    /** {@code super.onInventoryTick(...)}: Forge's default, nothing outside the armour. */
    public static void superOnInventoryTick(Item item, ItemStack stack, Level level, Player player, int slot, int selected) {}
}
