package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderCow;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderPig;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderPigZombie;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderZombieVillager;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import sun.misc.Unsafe;

/** The texture fields of vanilla renderers have 1.12.2's names, by which mods reach them, and what a mod puts there is what is drawn. */
class RendererTextureFields1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aTexturePutIntoTheFieldIsDrawn() throws Exception {
        drawsWhatIsPut(RenderCow.class, "COW_TEXTURES", "EntityCow");
        drawsWhatIsPut(RenderPig.class, "PIG_TEXTURES", "EntityPig");
        drawsWhatIsPut(RenderPigZombie.class, "ZOMBIE_PIGMAN_TEXTURE", "EntityPigZombie");
    }

    @Test
    void theZombieVillagersFieldsAreThere() throws Exception {
        for (String name : List.of("ZOMBIE_VILLAGER_TEXTURES", "ZOMBIE_VILLAGER_FARMER_LOCATION", "ZOMBIE_VILLAGER_LIBRARIAN_LOC",
                "ZOMBIE_VILLAGER_PRIEST_LOCATION", "ZOMBIE_VILLAGER_SMITH_LOCATION", "ZOMBIE_VILLAGER_BUTCHER_LOCATION")) {
            field(RenderZombieVillager.class, name);
        }
    }

    private static Field field(Class<?> renderer, String name) throws NoSuchFieldException {
        Field f = renderer.getDeclaredField(name);
        assertEquals(ResourceLocation.class, f.getType(), name);
        assertTrue(Modifier.isStatic(f.getModifiers()), name); // the build opens private shim members, so not their access
        return f;
    }

    private static <T> void drawsWhatIsPut(Class<T> renderer, String name, String entity) throws Exception {
        Field f = field(renderer, name);
        f.setAccessible(true);
        Object before = f.get(null);
        var other = new ResourceLocation("test:textures/other.png");
        var method = java.util.Arrays.stream(renderer.getDeclaredMethods())
                .filter(m -> m.getName().equals("getEntityTexture") && !m.isBridge() && m.getParameterTypes()[0].getSimpleName().equals(entity))
                .findFirst().orElseThrow();
        method.setAccessible(true);
        put(f, other);
        try {
            assertSame(other, method.invoke(Allocated.of(renderer), new Object[] {null}), name);
        } finally {
            put(f, before);
        }
    }

    /** As a mod does that has taken {@code final} off; Unsafe, for the field still has it in a plain test run. */
    private static void put(Field f, Object value) throws ReflectiveOperationException {
        var get = Unsafe.class.getDeclaredField("theUnsafe");
        get.setAccessible(true);
        Unsafe unsafe = (Unsafe) get.get(null);
        unsafe.putObject(unsafe.staticFieldBase(f), unsafe.staticFieldOffset(f), value);
    }
}
