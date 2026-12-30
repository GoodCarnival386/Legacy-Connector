package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge's item capabilities of a milk bucket, asked through a mod's {@code super.initCapabilities}. */
class MilkBuckets1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** A mod's milk bucket with an {@code initCapabilities} of its own reaches Forge's wrapper through the super call. */
    @Test
    void theSuperCallOfAMilkBucketGetsTheBucketHandler() {
        var provider = ForgeApi1201.superInitCapabilities(Items.MILK_BUCKET, new ItemStack(Items.MILK_BUCKET), null);
        assertNotNull(provider);
        assertTrue(provider.getCapability(legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER_ITEM, null).isPresent());
    }

    /** Forge gave the wrapper to {@code BucketItem} itself only, so a subclass's super call got nothing; so did any other item. */
    @Test
    void theSuperCallOfAnotherItemGetsNothing() {
        assertNull(ForgeApi1201.superInitCapabilities(Items.WATER_BUCKET, new ItemStack(Items.WATER_BUCKET), null));
        assertNull(ForgeApi1201.superInitCapabilities(Items.STICK, new ItemStack(Items.STICK), null));
    }
}
