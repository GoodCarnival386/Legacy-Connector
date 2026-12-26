package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.client.resources.IResourcePack;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;

class LegacyModPacksTest {
    private static IResourcePack pack(String... files) {
        var has = Set.of(files);
        return (IResourcePack) Proxy.newProxyInstance(LegacyModPacksTest.class.getClassLoader(), new Class<?>[] {IResourcePack.class},
                (p, method, args) -> method.getName().equals("resourceExists") ? has.contains(args[0].toString()) : null);
    }

    /** A content pack a mod registers for itself has no jar beside it: its models were never found, and the vehicles in it were given up. */
    @Test
    void aPackAModAddedServesItsFiles() {
        var file = new ResourceLocation("cars:textures/model/car.mqo");
        assertTrue(LegacyModPacks.serves(new IResourcePack[] {pack("cars:textures/model/car.mqo"), null}, file));
        assertFalse(LegacyModPacks.serves(new IResourcePack[] {pack(), null}, file));
    }

    @Test
    void aCustomPackServesOnlyWhatTheJarHasNot() {
        var file = new ResourceLocation("heroes:a.json");
        assertTrue(LegacyModPacks.serves(new IResourcePack[] {pack("heroes:a.json"), pack()}, file));
        assertFalse(LegacyModPacks.serves(new IResourcePack[] {pack("heroes:a.json"), pack("heroes:a.json")}, file));
    }
}
