package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import org.junit.jupiter.api.Test;

/**
 * Forge 1.18.2's {@code getRegistryType()} is the class the entry's registry was declared for, not the entry's own class: LibX registers an entry
 * only when it equals {@code getRegistrySuperType()} of the event's registry.
 */
class RegistryType1182Test {
    @Test
    void anEntryAnswersItsRegistrysClass() {
        assertEquals(Block.class, RegistryNames1182.registryTypeOf(StairBlock.class));
        assertEquals(Block.class, RegistryNames1182.registryTypeOf(Block.class));
        assertEquals(Item.class, RegistryNames1182.registryTypeOf(BlockItem.class));
    }

    @Test
    void anObjectOfNoRegistryAnswersItsOwnClass() {
        assertEquals(String.class, RegistryNames1182.registryTypeOf(String.class));
    }
}
