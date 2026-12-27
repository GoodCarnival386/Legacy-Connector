package org.kylebeep.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_13_2.migrate.Entity1132;

/** A mod effect's own drawing in the forms Forge 25 (a Gui for both, no matrix), 28 and 31 (the screen, no matrix) and 36 (a matrix) had, as translated. */
class EffectDrawing1165Test {
    static final List<Object> SEEN = new ArrayList<>();

    /** An effect needs the game's registries, whichever test ran before. */
    @BeforeAll
    static void game() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    static class Plain extends MobEffect {
        Plain() {
            super(MobEffectCategory.NEUTRAL, 0);
        }
    }

    static class Forge25 extends Plain {
        public void renderInventoryEffect(MobEffectInstance instance, Object gui, int x, int y, float z) {
            SEEN.add("inventory " + x + " " + y + " " + z);
        }

        public void renderHUDEffect(MobEffectInstance instance, Object gui, int x, int y, float z, float alpha) {
            SEEN.add(gui);
            SEEN.add("hud " + x + " " + y + " " + z + " " + alpha);
        }
    }

    static class Forge28 extends Plain {
        public void renderInventoryEffect(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen, int x, int y, float z) {
            SEEN.add("screen " + x + " " + y + " " + z);
        }
    }

    static class Forge36 extends Plain {
        public void renderHUDEffect(MobEffectInstance instance, Object gui, PoseStack pose, int x, int y, float z, float alpha) {
            SEEN.add(pose);
            SEEN.add("hud " + x + " " + y + " " + z + " " + alpha);
        }
    }

    /** A method of the mod's own with that name and other parameters. */
    static class Other extends Plain {
        public void renderHUDEffect(MobEffectInstance instance, Object gui, int x, int y, float z) {
            SEEN.add("wrong");
        }
    }

    private static MobEffectInstance of(MobEffect effect) {
        SEEN.clear();
        return new MobEffectInstance(Holder.direct(effect), 100);
    }

    @Test
    void everyFormIsFoundAndCalled() {
        Forge25 old = new Forge25();
        assertTrue(BlockItemClient1165.drawsHud(old) && BlockItemClient1165.drawsInventory(old));
        PoseStack pose = new PoseStack();
        BlockItemClient1165.renderHUDEffect(of(old), "gui", pose, 1, 2, 3, 0.5F);
        assertEquals(List.of("gui", "hud 1 2 3.0 0.5"), SEEN);
        BlockItemClient1165.renderInventoryEffect(of(old), null, pose, 4, 5, 6);
        assertEquals(List.of("inventory 4 5 6.0"), SEEN);

        assertFalse(BlockItemClient1165.drawsHud(new Forge28()));
        BlockItemClient1165.renderInventoryEffect(of(new Forge28()), null, pose, 4, 5, 6);
        assertEquals(List.of("screen 4 5 6.0"), SEEN);

        BlockItemClient1165.renderHUDEffect(of(new Forge36()), "gui", pose, 1, 2, 3, 0.5F);
        assertSame(pose, SEEN.get(0));
        assertEquals("hud 1 2 3.0 0.5", SEEN.get(1));

        assertFalse(BlockItemClient1165.drawsHud(new Other()) || BlockItemClient1165.drawsHud(new Plain()) || BlockItemClient1165.drawsInventory(new Plain()));
    }

    /** 1.13's two flags: not bad is not yet beneficial, and a bad effect stays bad. */
    @Test
    void theCategoryOfA1132Effect() {
        assertEquals(MobEffectCategory.HARMFUL, Entity1132.effectCategory(true));
        assertEquals(MobEffectCategory.NEUTRAL, Entity1132.effectCategory(false));
        MobEffect effect = new Plain();
        assertFalse(effect.isBeneficial() || Entity1132.isBadEffect(effect));
        assertSame(effect, Entity1132.beneficial(effect));
        assertTrue(effect.isBeneficial());
        MobEffect bad = new MobEffect(MobEffectCategory.HARMFUL, 0) {};
        assertTrue(Entity1132.isBadEffect(Entity1132.beneficial(bad)));
    }
}
