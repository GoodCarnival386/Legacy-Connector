package org.kylebeep.legacyconnector.v1_13_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

/** The cells of 1.13's sheet of particles by their pictures (compared pixel by pixel with 1.14.4's files). */
class Particle1132Test {
    private static final class Smoke extends Particle1132 {
        private net.minecraft.client.renderer.texture.TextureAtlasSprite given;

        private Smoke() {
            super(null, 0, 0, 0);
        }

        @Override
        public void func_187117_a(net.minecraft.client.renderer.texture.TextureAtlasSprite texture) {
            given = texture;
            super.func_187117_a(texture);
        }

        private net.minecraft.client.renderer.texture.TextureAtlasSprite drawn() {
            return sprite;
        }
    }

    /** {@code setParticleTexture} called on any {@code Particle} goes to the helper: the particle itself must get the sprite, or it draws the plain dot. */
    @Test
    void theHelperHandsTheSpriteToTheParticle() throws Exception {
        Smoke smoke = org.kylebeep.legacyconnector.Allocated.of(Smoke.class);
        var sprite = org.kylebeep.legacyconnector.Allocated.of(net.minecraft.client.renderer.texture.TextureAtlasSprite.class);
        org.kylebeep.legacyconnector.v1_13_2.migrate.Particles1132.setSprite(smoke, sprite);
        org.junit.jupiter.api.Assertions.assertSame(sprite, smoke.given);
        org.junit.jupiter.api.Assertions.assertSame(sprite, smoke.drawn());
    }

    /** The two constructors with the type a translated mod class calls them with (the later stages narrow the level only for the game's own class). */
    @Test
    void theConstructorsTakeAnyLevel() throws NoSuchMethodException {
        Particle1132.class.getDeclaredConstructor(Level.class, double.class, double.class, double.class);
        Particle1132.class.getDeclaredConstructor(Level.class, double.class, double.class, double.class, double.class, double.class, double.class);
    }

    @Test
    void theCellsOfTheSheet() {
        assertEquals("generic_0", Particle1132.cellName(0));
        assertEquals("generic_7", Particle1132.cellName(7));
        assertEquals("flame", Particle1132.cellName(48));
        assertEquals("heart", Particle1132.cellName(80));
        assertEquals("effect_3", Particle1132.cellName(131));
        assertEquals("spark_4", Particle1132.cellName(164));
        assertEquals("sga_z", Particle1132.cellName(250));
        assertEquals("generic_0", Particle1132.cellName(255));
    }
}
