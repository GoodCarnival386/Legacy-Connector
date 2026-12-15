package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Small 1.16.5 API whose shape 1.17 changed (forward stage A1, {@code forward/1.16.5/mc-calls.tsv}). */
public final class Misc1165 {
    private Misc1165() {}

    /** {@code Mth.sqrt(double)}: 1.17 kept only the float overload (1.16 answered a float for both). */
    public static float sqrt(double value) {
        return (float) Math.sqrt(value);
    }

    /** {@code Inventory.getCarried()}: since 1.17 the stack on the cursor belongs to the open menu. */
    public static ItemStack getCarried(Inventory inventory) {
        return inventory.player.containerMenu.getCarried();
    }

    public static void setCarried(Inventory inventory, ItemStack stack) {
        inventory.player.containerMenu.setCarried(stack);
    }

    /** Forge 36 {@code isAir(world, pos)}: 1.17 decides air by the block's properties only. */
    public static boolean isAir(BlockState state, BlockGetter level, BlockPos pos) {
        return state.isAir();
    }

    public static boolean isAir(Block block, BlockState state, BlockGetter level, BlockPos pos) {
        return state.isAir();
    }

    /** 1.16 {@code Slot.onTake} answered the stack it was given; 1.17's returns nothing. */
    public static ItemStack onTake(Slot slot, net.minecraft.world.entity.player.Player player, ItemStack stack) {
        slot.onTake(player, stack);
        return stack;
    }

    /** Forge 36's {@code IForgeBlock.hasTileEntity(state)} default: an {@code ITileEntityProvider} (1.17: {@code EntityBlock}) has one. */
    public static boolean baseHasTileEntity(Block block, BlockState state) {
        return block instanceof EntityBlock;
    }

    /** {@code block.hasTileEntity(state)}: the block's own override when a legacy class declares one. */
    public static boolean hasTileEntity(Block block, BlockState state) {
        java.lang.reflect.Method m = Harvest1165.override(block.getClass(), "hasTileEntity", BlockState.class);
        if (m == null) return baseHasTileEntity(block, state);
        try {
            return (Boolean) m.invoke(block, state);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error r) throw r;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Forge 36 {@code Entity.remove(keepData)}: kept data meant the entity was unloaded, not killed. */
    public static void remove(Entity entity, boolean keepData) {
        entity.remove(keepData ? Entity.RemovalReason.UNLOADED_TO_CHUNK : Entity.RemovalReason.DISCARDED);
    }

    /** The 1.16 field {@code Entity.removed}. */
    public static boolean isRemoved(Entity entity) {
        return entity.isRemoved();
    }

    /** A write of {@code Entity.removed = true}: the entity is discarded (1.17 removes with a reason); clearing it is not possible any more. */
    public static void setRemoved(Entity entity, boolean removed) {
        if (removed && !entity.isRemoved()) entity.discard();
    }

    // ------------------------------------------------------------------ menus

    /** 1.16 {@code clicked} answered the clicked slot's stack as it was before the click; 1.17's is void. */
    public static ItemStack clicked(net.minecraft.world.inventory.AbstractContainerMenu menu, int slotId, int button,
            net.minecraft.world.inventory.ClickType type, Player player) {
        ItemStack before = slotId >= 0 && slotId < menu.slots.size() ? menu.slots.get(slotId).getItem().copy() : ItemStack.EMPTY;
        menu.clicked(slotId, button, type, player);
        return before;
    }

    /** The value a {@code super.clicked(...)} answers in a legacy override (the caller rarely uses it). */
    public static ItemStack emptyStack() {
        return ItemStack.EMPTY;
    }
}
