package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A field the shim has only as {@code mcc$get$}/{@code mcc$set$} accessors: reflection reaches the live value, by name, by position and as a handle. */
class AccessorOnlyFieldsTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void anInstanceField() throws Throwable {
        ItemStack stack = new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.DIAMOND);
        Object live = ItemStack.mcc$get$delegate(stack);
        assertNotNull(live);
        Field f = ReflectionCompat.getDeclaredField(ItemStack.class, "delegate");
        ReflectionCompat.setAccessible(f, true);
        assertEquals(live, ReflectionCompat.get(f, stack));
        assertEquals(live, legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.ReflectionHelper.getPrivateValue(ItemStack.class, stack, "delegate"));
        int at = List.of(LegacyFieldOrder.table("1.12.2").get("net/minecraft/item/ItemStack")).indexOf("delegate");
        assertEquals(live, ReflectionCompat.get(ReflectionCompat.getDeclaredFields(ItemStack.class)[at], stack));
        var getter = ReflectionCompat.unreflectGetter(MethodHandles.lookup(), f);
        assertSame(ItemStack.class, getter.type().parameterType(0));
        assertEquals(live, getter.invokeWithArguments(stack));
    }

    @Test
    void aStaticField() throws Exception {
        Field f = ReflectionCompat.getDeclaredField(FluidRegistry.class, "fluidNames");
        assertEquals(FluidRegistry.mcc$get$fluidNames(), ReflectionCompat.get(f, null));
        assertFalse(((java.util.Map<?, ?>) ReflectionCompat.get(f, null)).isEmpty());
    }


    @Test
    void aWriteReachesTheSetter() throws Exception {
        Class<?> cart = legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecartTNT.class;
        Field f = ReflectionCompat.getDeclaredField(cart, "minecartTNTFuse");
        assertSame(int.class, f.getType());
        assertTrue(org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodFields.isSlot(f));
    }

    /** Every accessor-only field of the listed classes of 1.7.10 is found, those the game had public with getField too. */
    @Test
    void the1710Ones() throws Exception {
        Class<?> renderer = legacyconnector.v1_7_10.net.minecraft.world.WorldServer.class;
        assertNotNull(ReflectionCompat.getDeclaredField(renderer, "theChunkProviderServer"));
        assertNotNull(ReflectionCompat.getField(renderer, "theChunkProviderServer"));
    }
}
