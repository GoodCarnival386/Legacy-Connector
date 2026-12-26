package legacyconnector.v1_12_2.net.minecraft.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.PlacingItems;

class PlacedMeta1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void aBlockItemPlacesWhatItAnswersForTheStack() {
        var item = new PlacingItems.TagKinds(new PlacingItems.Plain());
        var stack = new ItemStack(item, 1, 0);
        var tag = new NBTTagCompound();
        tag.setInteger("kind", 3);
        stack.setTagCompound(tag);
        assertEquals(3, item.mcc$placedMeta(stack));
    }
}
