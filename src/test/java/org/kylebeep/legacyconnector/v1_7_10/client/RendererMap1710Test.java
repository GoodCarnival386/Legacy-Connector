package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.Render;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderEntity;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderManager;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderModernEntity;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityCow;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityMooshroom;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.7.10 drew every entity by {@code RenderManager.entityRenderMap}: a renderer a mod puts there for one of the game's own is that entity's. */
class RendererMap1710Test {
    private final Render mine = new RenderEntity();
    private RenderManager manager;

    private static void changed(boolean value) throws Exception {
        var f = RenderManager.class.getDeclaredField("mcc$changed");
        f.setAccessible(true);
        f.setBoolean(null, value);
    }

    @BeforeEach
    void manager() throws Exception {
        GameForTests.boot();
        changed(false);
        manager = new RenderManager();
    }

    @AfterEach
    void restore() throws Exception {
        changed(false);
    }

    @Test
    void theMapHoldsTheGamesRenderers() {
        boolean zombie = false, player = false;
        int all = 0;
        for (Class<?> cls : manager.entityRenderMap.keySet()) {
            all++;
            zombie |= cls == EntityZombie.class;
            player |= cls == EntityPlayer.class;
        }
        assertTrue(zombie && player);
        assertTrue(all > 40, all + " renderers");
        assertNull(manager.registeredRenderer(EntityZombie.class), "none of them is a mod's");
        assertNull(manager.registeredRenderer(EntityPlayer.class));
        assertFalse(RenderManager.mcc$mayReplace());
    }

    @Test
    void aRendererPutForOneOfTheGamesReplacesIt() {
        Render before = manager.entityRenderMap.put(EntityPig.class, mine);
        assertNotNull(before, "1.7.10's map had one");
        assertNotSame(mine, before);
        assertTrue(RenderManager.mcc$mayReplace());
        assertSame(mine, manager.mcc$replacement(EntityPig.class));
        assertSame(mine, manager.getEntityClassRenderObject(EntityPig.class));
        manager.entityRenderMap.put(EntityPig.class, before);
        assertNull(manager.mcc$replacement(EntityPig.class), "the game's own was put back");
    }

    /** 1.7.10's map had a renderer for the mushroom cow, so one put for the cow was never found for it. */
    @Test
    void aSubclassWithARendererOfItsOwnKeepsIt() {
        manager.entityRenderMap.put(EntityCow.class, mine);
        assertSame(RenderModernEntity.INSTANCE, manager.getEntityClassRenderObject(EntityMooshroom.class));
        assertNull(manager.mcc$replacement(EntityMooshroom.class));
        assertNull(manager.registeredRenderer(EntityMooshroom.class), "nothing was written down for it");
    }

    @Test
    void entitiesOfLaterGamesAreNotTheOldOnes() {
        assertTrue(VanillaOverrideRenderer1710.classOf(EntityType.WITHER_SKELETON));
        assertTrue(VanillaOverrideRenderer1710.classOf(EntityType.DONKEY));
        for (var type : new EntityType<?>[] {EntityType.HUSK, EntityType.STRAY, EntityType.LLAMA, EntityType.PLAYER}) {
            assertFalse(VanillaOverrideRenderer1710.classOf(type), type.toString());
        }
    }
}
