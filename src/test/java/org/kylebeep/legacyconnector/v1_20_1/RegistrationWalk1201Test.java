package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;
import legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** While mods register, a walk of the blocks or items leaves out the game's entries the walking mod's version did not have. */
class RegistrationWalk1201Test {
    private static final ResourceLocation TUFF_BRICKS = ResourceLocation.withDefaultNamespace("tuff_bricks");

    private final Supplier<String> caller = RegistrationWalk1201.caller;

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @AfterEach
    void restore() {
        RegistrationWalk1201.caller = caller;
        RegistrationWalk1201.mcc$reopen();
    }

    private static Set<Block> walk() {
        Set<Block> out = new HashSet<>();
        ForgeRegistries.BLOCKS.iterator().forEachRemaining(out::add);
        return out;
    }

    @Test
    void anOlderModsWalkHasNoNewerBlocks() {
        RegistrationWalk1201.caller = () -> "1.20.1";
        Set<Block> seen = walk();
        assertTrue(seen.contains(Blocks.STONE));
        assertTrue(seen.contains(Blocks.SHORT_GRASS), "renamed, not new: 1.20.1 had it as grass");
        assertFalse(seen.contains(Blocks.TUFF_BRICKS));
        assertFalse(seen.contains(Blocks.CRAFTER));
        var values = ForgeRegistries.BLOCKS.getValues();
        assertEquals(seen.size(), values.size());
        assertEquals(seen.size(), values.stream().toArray().length);
        var names = ForgeRegistries.BLOCKS.getKeys();
        assertEquals(seen.size(), names.size());
        assertFalse(names.stream().anyMatch(TUFF_BRICKS::equals));
        assertTrue(names.contains(TUFF_BRICKS), "a lookup, as containsKey");
        assertFalse(ForgeRegistries.BLOCKS.getEntries().stream().anyMatch(e -> e.getValue() == Blocks.TUFF_BRICKS));
        assertFalse(ForgeRegistries.ITEMS.getValues().stream().anyMatch(i -> i == net.minecraft.world.item.Items.MACE));
        // lookups by name answer as before
        assertSame(Blocks.TUFF_BRICKS, ForgeRegistries.BLOCKS.getValue(TUFF_BRICKS));
        assertTrue(ForgeRegistries.BLOCKS.containsKey(TUFF_BRICKS));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void aKeptSetOfNamesShowsWhatIsRegisteredLater() {
        RegistrationWalk1201.caller = () -> "1.20.1";
        var registry = new net.minecraft.core.MappedRegistry<Object>((net.minecraft.resources.ResourceKey) Registries.BLOCK, com.mojang.serialization.Lifecycle.stable());
        Set<ResourceLocation> kept = legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistry.mcc$keysView(registry);
        assertTrue(kept.isEmpty());
        ResourceLocation own = ResourceLocation.fromNamespaceAndPath("test", "later");
        for (ResourceLocation id : new ResourceLocation[] {own, TUFF_BRICKS}) {
            assertFalse(kept.contains(id));
            registry.register(net.minecraft.resources.ResourceKey.create(registry.key(), id), id.toString(), net.minecraft.core.RegistrationInfo.BUILT_IN);
            assertTrue(kept.contains(id));
        }
        assertEquals(java.util.List.of(own), java.util.List.copyOf(kept), "the game's newer block is not walked yet");
        RegistrationWalk1201.registrationOver();
        assertEquals(Set.of(own, TUFF_BRICKS), Set.copyOf(kept));
        assertEquals(2, kept.size());
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class, () -> kept.remove(own));
    }

    @Test
    void afterRegistrationAndForOtherCallersTheWalkHasEverything() {
        RegistrationWalk1201.caller = () -> "";
        assertEquals(BuiltInRegistries.BLOCK.size(), walk().size(), "a native mod, or the layer itself");
        RegistrationWalk1201.caller = () -> "1.20.1";
        RegistrationWalk1201.registrationOver();
        assertTrue(walk().contains(Blocks.TUFF_BRICKS));
        assertEquals(BuiltInRegistries.BLOCK.size(), ForgeRegistries.BLOCKS.getValues().size());
    }

    @Test
    void eachVersionHasItsOwnList() {
        RegistrationWalk1201.caller = () -> "1.16.5";
        assertFalse(walk().contains(Blocks.COPPER_BLOCK));
        RegistrationWalk1201.caller = () -> "1.18.2";
        assertTrue(walk().contains(Blocks.COPPER_BLOCK));
        assertFalse(walk().contains(Blocks.CHERRY_PLANKS));
        assertEquals("1.16.5", RegistrationWalk1201.listFor("1.14.4"));
        assertEquals("1.18.2", RegistrationWalk1201.listFor("1.17.1"));
        assertEquals("1.20.1", RegistrationWalk1201.listFor("1.19.4"));
        assertNull(RegistrationWalk1201.listFor("1.21.1"));
        assertNull(RegistrationWalk1201.hidden(Registries.ENTITY_TYPE), "blocks and items only");
    }
}
