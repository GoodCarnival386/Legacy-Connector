package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.core.InventorySlots;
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

    /** A hosted item class with an {@code inventoryTick} of its own, or one the layer made from its {@code onArmorTick} ({@code mc-bridges.tsv}). */
    private static final ClassValue<Boolean> TICKS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return ShareTags1201.hosted(type, void.class, "inventoryTick", ItemStack.class, Level.class, Entity.class, int.class, boolean.class) != null;
        }
    };

    private InventoryTicks1201() {}

    /**
     * The slot 1.20.1 handed {@code inventoryTick}: the place inside the stack's own list (Forge's {@code IForgeItem.onInventoryTick}: the armour slots are 0
     * to 3 and the off hand is 0), where 1.21.1 counts on over the whole inventory (36 to 39 and 40). A stack that 1.20.1 told apart by its slot, and the
     * worn armour's {@code onArmorTick} ({@link Round9Compat#wornBy}), were never found. Any other item keeps the slot of 1.21.1.
     */
    public static int listSlot(Inventory inventory, ItemStack stack, int slot) {
        return slot >= inventory.items.size() && TICKS.get(stack.getItem().getClass()) ? InventorySlots.inList(inventory, slot) : slot;
    }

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
        if (own == null) return;
        try {
            own.invoke(item, stack, level, player, slot, selected);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Throwable cause = e instanceof java.lang.reflect.InvocationTargetException && e.getCause() != null ? e.getCause() : e;
            if (FAILURES.getAndIncrement() < 5) LOG.warn("onInventoryTick of {} failed: {}", item.getClass().getName(), cause.toString());
        }
    }

    /** {@code super.onInventoryTick(...)}: Forge's default, nothing outside the armour. */
    public static void superOnInventoryTick(Item item, ItemStack stack, Level level, Player player, int slot, int selected) {}
}
