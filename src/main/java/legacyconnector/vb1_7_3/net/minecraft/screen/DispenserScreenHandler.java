package legacyconnector.vb1_7_3.net.minecraft.screen;

import legacyconnector.vb1_7_3.net.minecraft.block.entity.DispenserBlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.inventory.Inventory;
import legacyconnector.vb1_7_3.net.minecraft.screen.slot.Slot;

/**
 * Beta 1.7.3 {@code ContainerDispenser}: the dispenser's 3x3 slots, then the player's inventory and hotbar. It has no quick move of its own:
 * the base class' one (nothing moves) is what Beta had.
 */
public class DispenserScreenHandler extends ScreenHandler {
    private DispenserBlockEntity dispenserBlockEntity;

    public DispenserScreenHandler(Inventory playerInventory, DispenserBlockEntity dispenser) {
        this.dispenserBlockEntity = dispenser;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) addSlot(new Slot(dispenser, col + row * 3, 62 + col * 18, 17 + row * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return dispenserBlockEntity.canPlayerUse(player);
    }
}
