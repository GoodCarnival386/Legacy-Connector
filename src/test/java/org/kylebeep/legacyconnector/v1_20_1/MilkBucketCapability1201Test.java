package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;

/** Forge gave every milk bucket, a mod's subclass too, a bucket's fluid handler. */
class MilkBucketCapability1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aModsMilkBucketGetsTheHandlerAndNoOtherItemDoes() throws ReflectiveOperationException {
        RegisterCapabilitiesEvent event = Allocated.of(RegisterCapabilitiesEvent.class);
        OpenItemRegistry open = OpenItemRegistry.open();
        try {
            Item own = new MilkBucketItem(new Item.Properties()) {
            };
            assertNull(new ItemStack(own).getCapability(Capabilities.FluidHandler.ITEM));
            Forge1201Runtime.milkBucket(event, own);
            assertInstanceOf(FluidBucketWrapper.class, new ItemStack(own).getCapability(Capabilities.FluidHandler.ITEM));
        } finally {
            open.restore();
        }
        Forge1201Runtime.milkBucket(event, Items.STICK);
        assertNull(new ItemStack(Items.STICK).getCapability(Capabilities.FluidHandler.ITEM));
    }
}
