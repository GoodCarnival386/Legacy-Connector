package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.server.level.ServerLevel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.GameForTests;
import org.kylepitcock.legacyconnector.core.worldgen.RegionRef;
import testmod1710.HostHooks1710;

/** A 1.7.10 world asks its provider for the time of day and the biome of a place, and the provider its world type for the clouds, as Forge did. */
class WorldProviderAnswers1710Test {
    private static sun.misc.Unsafe unsafe;

    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        GameForTests.boot();
        var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        unsafe = (sun.misc.Unsafe) field.get(null);
    }

    private static void put(Object target, Class<?> owner, String name, Object value) throws ReflectiveOperationException {
        unsafe.putObject(target, unsafe.objectFieldOffset(owner.getDeclaredField(name)), value);
    }

    @Test
    void theProviderAnswersForItsWorld() throws ReflectiveOperationException {
        var level = (ServerLevel) unsafe.allocateInstance(ServerLevel.class);
        var world = (World) unsafe.allocateInstance(World.class);
        put(world, World.class, "mcc$level", new RegionRef(level));
        var provider = new HostHooks1710.SunnyProvider();
        provider.biome = (BiomeGenBase) unsafe.allocateInstance(BiomeGenBase.class);
        put(world, World.class, "mcc$provider", provider);
        provider.worldObj = world;
        assertTrue(world.isDaytime());
        assertSame(provider.biome, world.getBiomeGenForCoords(3, 4));
    }

    @Test
    void theWorldTypeSaysHowHighTheCloudsAre() throws ReflectiveOperationException {
        var provider = new HostHooks1710.SunnyProvider();
        assertEquals(128, provider.getCloudHeight());
        put(provider, WorldProvider.class, "terrainType", unsafe.allocateInstance(HostHooks1710.HighClouds.class));
        assertEquals(200, provider.getCloudHeight());
    }
}
