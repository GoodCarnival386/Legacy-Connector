package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.junit.jupiter.api.Test;

/**
 * Forge 36's {@code RegistryObject.of(name, type, modid)} found the registry of {@code type} when object holders were applied: a holder asked for
 * before a mod's own registry of that class was named waits, then takes the registry's key.
 */
class WaitingHolder1182Test {
    static class Thing {}

    static class SubThing extends Thing {}

    @Test
    void holderAskedBeforeTheRegistryIsNamedTakesItsKey() {
        DeferredHolder<?, ?> h = Registries1182.holder(ResourceLocation.parse("mymod:gear"), SubThing.class, "mymod");
        assertEquals(Registries1182.waitingKey(SubThing.class).location(), h.getKey().registry());
        ResourceKey<? extends Registry<?>> key = ResourceKey.createRegistryKey(ResourceLocation.parse("mymod:things"));
        Registries1182.named(Thing.class, key);
        assertEquals(key.location(), h.getKey().registry());
        assertEquals(ResourceLocation.parse("mymod:gear"), h.getId());
        // asked after: the registry at once
        assertEquals(key.location(), Registries1182.holder(ResourceLocation.parse("mymod:cog"), Thing.class, "mymod").getKey().registry());
    }
}
