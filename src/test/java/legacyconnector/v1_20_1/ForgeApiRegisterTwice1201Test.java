package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.serialization.Lifecycle;
import java.lang.reflect.Constructor;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.junit.jupiter.api.Test;

/** Forge's tolerance of the same object registered twice under one name ({@link ForgeApi1201#alreadyRegistered}). */
class ForgeApiRegisterTwice1201Test {
    private static final ResourceKey<Registry<Object>> KEY = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("lctest", "things"));

    private static RegisterEvent event(Registry<?> registry) throws ReflectiveOperationException {
        Constructor<RegisterEvent> c = RegisterEvent.class.getDeclaredConstructor(ResourceKey.class, Registry.class);
        c.setAccessible(true);
        return c.newInstance(KEY, registry);
    }

    @Test
    void theSameObjectTwiceIsRegisteredOnce() throws ReflectiveOperationException {
        MappedRegistry<Object> registry = new MappedRegistry<>(KEY, Lifecycle.stable());
        RegisterEvent event = event(registry);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lctest", "thing");
        Object thing = new Object();
        // a DeferredRegister entry and a RegisterEvent handler of one mod, both registering the same object
        ForgeApi1201.registerEventValue(event, KEY, id, () -> thing);
        ForgeApi1201.registerEventHelper(event, KEY, helper -> ((RegisterEvent.RegisterHelper<Object>) helper).register(id, thing));
        assertSame(thing, registry.get(id));
        assertEquals(1, registry.size());
    }

    @Test
    void anotherObjectUnderATakenNameStillFails() throws ReflectiveOperationException {
        MappedRegistry<Object> registry = new MappedRegistry<>(KEY, Lifecycle.stable());
        RegisterEvent event = event(registry);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lctest", "thing");
        ForgeApi1201.registerEventValue(event, KEY, id, Object::new);
        assertThrows(IllegalStateException.class, () -> ForgeApi1201.registerEventValue(event, KEY, id, Object::new));
    }
}
