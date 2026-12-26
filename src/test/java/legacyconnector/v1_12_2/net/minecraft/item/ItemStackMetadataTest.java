package legacyconnector.v1_12_2.net.minecraft.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.OwnMetaItems;

class ItemStackMetadataTest {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void anItemThatAnswersItselfIsAsked() {
        ItemStack stack = new ItemStack(new OwnMetaItems.InTag(), 1, 7);
        stack.getOrCreateSubCompound("other");
        stack.getTagCompound().setInteger("kind", 3);
        assertEquals(3, stack.getMetadata());
        assertEquals(7, stack.mcc$rawDamage());
        assertEquals(7, stack.getItemDamage());
        assertEquals(7, stack.copy().mcc$rawDamage());
    }

    @Test
    void anAnswerThatAsksTheStackGetsTheStoredValue() {
        assertEquals(105, new ItemStack(new OwnMetaItems.AskingAgain(), 1, 5).getMetadata());
        assertEquals(10, new ItemStack(new OwnMetaItems.Above(), 1, 5).getMetadata());
        assertEquals(5, new ItemStack(new Item(), 1, 5).getMetadata());
    }

    @Test
    void theStoredValueIsWhatIsSavedAndReadBack() {
        Item item = new OwnMetaItems.InTag();
        NBTTagCompound saved = new ItemStack(item, 1, 7).writeToNBT(new NBTTagCompound());
        assertEquals(7, saved.getShort("Damage"));
        ItemStack read = new ItemStack(item, 1, 0);
        read.mcc$readFromNBT(saved, item);
        assertEquals(7, read.mcc$rawDamage());
        assertEquals(0, read.getMetadata());
    }
}
