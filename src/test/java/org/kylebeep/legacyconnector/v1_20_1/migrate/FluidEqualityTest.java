package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.invoke.CallSite;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge's rule for equal fluid stacks: the same fluid and tag, whatever the amount. */
class FluidEqualityTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static FluidStack water(int amount) {
        return new FluidStack(Fluids.WATER, amount);
    }

    private static FluidStack tagged(int amount, String value) {
        FluidStack s = water(amount);
        CompoundTag tag = new CompoundTag();
        tag.putString("Potion", value);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return s;
    }

    @Test
    void fluidAndTagDecideNotTheAmount() {
        assertTrue(FluidEquality.equal(water(1), water(1000)));
        assertEquals(FluidEquality.hash(water(1)), FluidEquality.hash(water(1000)));
        assertFalse(FluidEquality.equal(water(1), new FluidStack(Fluids.LAVA, 1)));
        assertFalse(FluidEquality.equal(water(1), tagged(1, "a")));
        assertTrue(FluidEquality.objectsEqual(tagged(1, "a"), tagged(5, "a")));
        assertFalse(FluidEquality.objectsEqual(tagged(1, "a"), tagged(1, "b")));
        assertFalse(FluidEquality.objectsEqual(water(1), null));
        assertFalse(FluidEquality.equal(water(1), "water"));
    }

    @Test
    void otherObjectsAsBefore() {
        assertTrue(FluidEquality.objectsEqual(null, null));
        assertTrue(FluidEquality.equal("a", new String("a")));
        assertThrows(NullPointerException.class, () -> FluidEquality.equal(null, "a"));
        assertEquals(java.util.Objects.hash("a", null, 3), FluidEquality.hashAll(new Object[] {"a", null, 3}));
        assertEquals(FluidEquality.hashAll(new Object[] {"a", water(1)}), FluidEquality.hashAll(new Object[] {"a", water(2)}));
    }

    @Test
    void aMapFindsTheKeyItHolds() {
        Map<FluidStack, String> map = new HashMap<>();
        FluidStack first = water(1);
        map.put(first, "water");
        assertSame(first, FluidEquality.keyIn(map, water(1000)));
        assertEquals("water", map.get(FluidEquality.keyIn(map, water(1000))));
        FluidStack other = tagged(1, "a");
        assertSame(other, FluidEquality.keyIn(map, other));
        Map<Object, String> identity = new java.util.IdentityHashMap<>(map);
        FluidStack asked = water(1);
        assertSame(asked, FluidEquality.keyIn(identity, asked), "a map with its own comparison is left alone");
    }

    @Test
    void theKeysAreLookedThroughWhileAnotherThreadAddsOne() throws Exception {
        Map<FluidStack, String> map = new org.kylebeep.legacyconnector.core.client.ModelCacheMaps.Hash<>();
        for (int i = 0; i < 200; i++) map.put(tagged(1, "k" + i), "");
        java.util.concurrent.atomic.AtomicBoolean done = new java.util.concurrent.atomic.AtomicBoolean();
        Thread adder = new Thread(() -> {
            for (int i = 0; i < 4000; i++) map.put(new FluidStack(Fluids.LAVA, 1), "");
            done.set(true);
        });
        adder.start();
        FluidStack absent = tagged(1, "absent");
        try {
            do assertSame(absent, FluidEquality.keyIn(map, absent));
            while (!done.get());
        } finally {
            adder.join();
        }
    }

    public record Seen(FluidStack stack, int level) {}

    @Test
    void aRecordWithAStack() throws Throwable {
        MethodHandles.Lookup lookup = MethodHandles.lookup();
        MethodHandle[] getters = {lookup.findGetter(Seen.class, "stack", FluidStack.class), lookup.findGetter(Seen.class, "level", int.class)};
        MethodHandle equals = ((CallSite) FluidEquality.bootstrap(lookup, "equals", MethodType.methodType(boolean.class, Seen.class, Object.class), Seen.class,
                "stack;level", getters)).dynamicInvoker();
        MethodHandle hash = ((CallSite) FluidEquality.bootstrap(lookup, "hashCode", MethodType.methodType(int.class, Seen.class), Seen.class,
                "stack;level", getters)).dynamicInvoker();
        Seen a = new Seen(water(1), 2), b = new Seen(water(9), 2);
        assertNotEquals(a, b, "what the record does without the layer");
        assertTrue((boolean) equals.invoke(a, (Object) b));
        assertEquals((int) hash.invoke(a), (int) hash.invoke(b));
        assertFalse((boolean) equals.invoke(a, (Object) new Seen(water(1), 3)));
        assertFalse((boolean) equals.invoke(a, (Object) new Seen(null, 2)));
        assertTrue((boolean) equals.invoke(new Seen(null, 2), (Object) new Seen(null, 2)));
    }
}
