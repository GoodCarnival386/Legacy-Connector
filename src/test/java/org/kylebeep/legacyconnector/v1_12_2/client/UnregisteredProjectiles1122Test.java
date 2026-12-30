package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.Render;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderEntity;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderFireball;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderManager;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityLargeFireball;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.entity.Hosts1122;
import org.kylebeep.legacyconnector.v1_12_2.entity.ProjectileHost1122;
import testmod1122.Thrown1122;

/** 1.12.2 never sent an unregistered class to its client: a fireball arrived as the large one, a thrown thing not at all. */
class UnregisteredProjectiles1122Test {
    private static Map<Object, Object> fallback;
    private static Map<Object, Object> before;

    @SuppressWarnings("unchecked")
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        GameForTests.entities();
        var field = Hosts1122.class.getDeclaredField("FALLBACK");
        field.setAccessible(true);
        fallback = (Map<Object, Object>) field.get(null);
        before = new HashMap<>(fallback);
        fallback.put(Hosts1122.Kind.PROJECTILE, EntityType.MARKER);
    }

    @AfterAll
    static void restore() {
        fallback.clear();
        fallback.putAll(before);
    }

    private static <T extends Entity> T hosted(T entity, EntityType<?> type) throws Exception {
        var host = Allocated.of(ProjectileHost1122.class);
        Allocated.set(host, net.minecraft.world.entity.Entity.class, "type", type);
        entity.mcc$entity = host;
        return entity;
    }

    private static final Render<?> BOX = box();
    private static final Render<?> LARGE = large();

    private static Render<?> box() {
        try {
            return Allocated.of(RenderEntity.class);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static Render<?> large() {
        try {
            return Allocated.of(RenderFireball.class);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static RenderManager manager() throws Exception {
        var manager = Allocated.of(RenderManager.class);
        var map = Class.forName(RenderManager.class.getName() + "$RenderMap").getDeclaredConstructor(RenderManager.class);
        map.setAccessible(true);
        Allocated.set(manager, RenderManager.class, "entityRenderMap", map.newInstance(manager));
        Allocated.set(manager, RenderManager.class, "mcc$loaded", new HashSet<>());
        Allocated.set(manager, RenderManager.class, "mcc$placeholder", BOX);
        Allocated.set(manager, RenderManager.class, "mcc$vanillaRenderers", new HashMap<>(Map.of(EntityLargeFireball.class, LARGE)));
        return manager;
    }

    @Test
    void anUnregisteredFireballIsTheLargeOne() throws Exception {
        var ball = hosted(new Thrown1122.Ball((World) null), EntityType.MARKER);
        assertSame(LARGE, manager().getEntityRenderObject(ball));
    }

    @Test
    void anUnregisteredThrowableIsNotDrawn() throws Exception {
        var letter = hosted(new Thrown1122.Letter((World) null), EntityType.MARKER);
        Render<Entity> render = manager().getEntityRenderObject(letter);
        assertNotSame(BOX, render, "no white box");
        assertFalse(render.shouldRender(letter, null, 0, 0, 0));
    }

    @Test
    void registeredOnesWithoutARendererKeepTheBox() throws Exception {
        assertSame(BOX, manager().getEntityRenderObject(hosted(new Thrown1122.Ball((World) null), EntityType.PIG)));
        assertSame(BOX, manager().getEntityRenderObject(hosted(new Thrown1122.Letter((World) null), EntityType.PIG)));
    }
}
