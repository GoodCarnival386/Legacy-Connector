package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderDragon;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityDragon;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityEnderCrystal;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2 drew a beam from the crystal that healed a dragon, a mod's dragon too. */
class DragonBeam1122Test {
    @BeforeAll
    static void boot(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(dir);
        GameForTests.boot();
        GameForTests.living();
    }

    public static class Dragon extends EntityDragon {
        public Dragon() {
            super((World) null);
        }
    }

    public static class Seen extends RenderDragon {
        public List<String> bound;

        public Seen() {
            super(null);
        }

        @Override
        public void bindTexture(ResourceLocation location) {
            bound.add(location.toString());
        }
    }

    @Test
    void aCrystalHealingAModsDragonShowsItsBeam() throws Exception {
        var renderer = Allocated.of(Seen.class);
        renderer.bound = new ArrayList<>();
        var dragon = new Dragon();
        var set = EntityDragon.class.getMethod("mcc$set$healingEnderCrystal", EntityDragon.class, EntityEnderCrystal.class);
        renderer.doRender((EntityDragon) dragon, 0, 0, 0, 0, 0);
        assertEquals(List.of(), renderer.bound);
        set.invoke(null, dragon, new EntityEnderCrystal((World) null));
        renderer.doRender((EntityDragon) dragon, 0, 0, 0, 0, 0);
        assertEquals(List.of("minecraft:textures/entity/endercrystal/endercrystal_beam.png"), renderer.bound);
    }
}
