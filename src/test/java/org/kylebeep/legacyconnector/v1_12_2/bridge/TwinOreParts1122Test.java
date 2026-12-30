package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.IdentityHashMap;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.TwinOreBlock1122;

/** A block of several ores stands in the world as one deepslate block per ore, while the items of all of them place the first one's (#311). */
class TwinOreParts1122Test {
    private static final class Ores extends Block {
        Ores() {
            super(Material.ROCK);
        }
    }

    @Test
    void anItemIsOfEveryDeepslateBlockOfItsOldBlock() throws ReflectiveOperationException {
        GameForTests.boot();
        var registry = (MappedRegistry<?>) BuiltInRegistries.BLOCK;
        var intrusive = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
        intrusive.setAccessible(true);
        Object held = intrusive.get(registry);
        boolean frozen = registry.frozen;
        registry.frozen = false;
        if (held == null) intrusive.set(registry, new IdentityHashMap<>());
        try {
            Block ores = new Ores();
            var first = new TwinOreBlock1122(ores, BlockBehaviour.Properties.of());
            var second = new TwinOreBlock1122(ores, BlockBehaviour.Properties.of());
            var other = new TwinOreBlock1122(new Ores(), BlockBehaviour.Properties.of());
            assertTrue(TwinOres1122.sameOreBlock(first, first));
            assertTrue(TwinOres1122.sameOreBlock(first, second), "the second ore of the block");
            assertFalse(TwinOres1122.sameOreBlock(first, other), "another block's ore");
            assertFalse(TwinOres1122.sameOreBlock(first, Blocks.STONE));
        } finally {
            intrusive.set(registry, held);
            registry.frozen = frozen;
        }
    }
}
