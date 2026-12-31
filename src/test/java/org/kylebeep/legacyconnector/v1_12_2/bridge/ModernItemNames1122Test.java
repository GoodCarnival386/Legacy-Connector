package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.kylebeep.legacyconnector.NumberTablesReset;
import org.kylebeep.legacyconnector.util.RegistryAsItWas;

/** Forge 1.12.2's item registry finds the item of every mod by its name. */
@ExtendWith(NumberTablesReset.class)
class ModernItemNames1122Test {
    private static final ResourceLocation NAME = new ResourceLocation("modernitemnames", "gear");
    private RegistryAsItWas items;

    @BeforeEach
    void open() throws Exception {
        items = RegistryAsItWas.open(BuiltInRegistries.ITEM);
    }

    @AfterEach
    void takeOut() throws Exception {
        Registries1122.ITEMS.remove(NAME);
        items.restore();
    }

    private static net.minecraft.world.item.Item register() {
        return Registry.register(BuiltInRegistries.ITEM, net.minecraft.resources.ResourceLocation.parse(NAME.toString()),
                new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties()));
    }

    private static Item ofStack(net.minecraft.world.item.Item modern) {
        return Stacks1122.fromModern(new net.minecraft.world.item.ItemStack(modern)).getItem();
    }

    @Test
    void theNameFindsWhatAStackHolds() {
        assertNull(Item.getByNameOrId(NAME.toString()), "nobody has it yet");
        var modern = register();
        Item byName = Item.getByNameOrId(NAME.toString());
        assertNotNull(byName);
        assertSame(byName, ofStack(modern));
        assertSame(byName, Item.REGISTRY.getObject(NAME));
        assertTrue(Item.REGISTRY.containsKey(NAME));
        assertEquals(NAME, byName.getRegistryName());
        assertSame(byName, Item.getItemById(Item.getIdFromItem(byName)));
        assertSame(modern, Stacks1122.toModern(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(byName)).getItem());
    }

    @Test
    void alsoAfterAStackWasSeen() {
        Item item = ofStack(register());
        assertSame(item, Item.getByNameOrId(NAME.toString()));
        assertNull(Item.getByNameOrId("modernitemnames:other"));
    }
}
