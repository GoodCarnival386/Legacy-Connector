package legacyconnector.v1_7_10.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityHorse;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.inventory.ContainerHorseInventory;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryBasic;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The armour slot of a horse's window asks the animal (ContainerHorseInventory$2: canWearArmor), whatever its type: a mod's mount answers for itself. */
class HorseWindow1710Test {
    private static final class Mount extends EntityHorse {
        boolean armor;

        Mount() {
            super((World) null);
        }

        @Override
        public int getHorseType() {
            return 1;
        }

        @Override
        public boolean isChested() {
            return false;
        }

        @Override
        public boolean canWearArmor() {
            return armor;
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Slot armorSlot(boolean wears) throws ReflectiveOperationException {
        Mount mount = Allocated.of(Mount.class);
        mount.armor = wears;
        var window = new ContainerHorseInventory(new InventoryBasic("player", true, 36), new InventoryBasic("horse", true, 2), mount);
        assertEquals(38, window.inventorySlots.size());
        return window.getSlot(1);
    }

    @Test
    void aMountThatWearsArmorTakesIt() throws ReflectiveOperationException {
        Slot slot = armorSlot(true);
        assertTrue(slot.isItemValid(new ItemStack(Items.iron_horse_armor)));
        assertFalse(slot.isItemValid(new ItemStack(Items.saddle)));
        assertTrue(slot.canBeHovered());
    }

    @Test
    void aMountWithoutArmorHasNoSuchSlot() throws ReflectiveOperationException {
        Slot slot = armorSlot(false);
        assertFalse(slot.isItemValid(new ItemStack(Items.iron_horse_armor)));
        assertFalse(slot.canBeHovered());
    }
}
