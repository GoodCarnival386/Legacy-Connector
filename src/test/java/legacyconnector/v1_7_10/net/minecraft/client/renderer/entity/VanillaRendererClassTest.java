package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityCow;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod's mob without a renderer of its own is drawn by the one of the vanilla mob it extends (it was invisible, #721). */
class VanillaRendererClassTest {
    private abstract static class ModZombie extends EntityZombie {
        private ModZombie() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }
    }

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theClosestVanillaClassWithARendererIsFound() {
        assertSame(EntityZombie.class, RenderManager.mcc$vanillaClass(ModZombie.class));
        assertSame(EntityCow.class, RenderManager.mcc$vanillaClass(EntityCow.class));
        assertNull(RenderManager.mcc$vanillaClass(EntityLiving.class));
        assertNull(RenderManager.mcc$vanillaClass(EntityPlayer.class));
    }
}
