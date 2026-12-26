package org.kylebeep.legacyconnector.v1_20_1.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.DripParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * The provider classes {@code DripParticle.XxxProvider} had up to 1.20.1; 1.21.1 has a static method per particle instead. Mods extend them for drips of
 * their own fluids (their override makes the particle and they keep using the inherited {@code sprite}).
 */
public final class DripProviders1201 {
    private DripProviders1201() {}

    private interface Maker {
        TextureSheetParticle make(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz);
    }

    public abstract static class Provider implements ParticleProvider<SimpleParticleType> {
        protected final SpriteSet sprite;
        private final Maker maker;

        private Provider(SpriteSet sprite, Maker maker) {
            this.sprite = sprite;
            this.maker = maker;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            TextureSheetParticle particle = maker.make(type, level, x, y, z, dx, dy, dz);
            if (particle != null) particle.pickSprite(sprite);
            return particle;
        }
    }

    public static class WaterHangProvider extends Provider {
        public WaterHangProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createWaterHangParticle);
        }
    }

    public static class WaterFallProvider extends Provider {
        public WaterFallProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createWaterFallParticle);
        }
    }

    public static class LavaHangProvider extends Provider {
        public LavaHangProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createLavaHangParticle);
        }
    }

    public static class LavaFallProvider extends Provider {
        public LavaFallProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createLavaFallParticle);
        }
    }

    public static class LavaLandProvider extends Provider {
        public LavaLandProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createLavaLandParticle);
        }
    }

    public static class HoneyHangProvider extends Provider {
        public HoneyHangProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createHoneyHangParticle);
        }
    }

    public static class HoneyFallProvider extends Provider {
        public HoneyFallProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createHoneyFallParticle);
        }
    }

    public static class HoneyLandProvider extends Provider {
        public HoneyLandProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createHoneyLandParticle);
        }
    }

    public static class DripstoneWaterHangProvider extends Provider {
        public DripstoneWaterHangProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createDripstoneWaterHangParticle);
        }
    }

    public static class DripstoneWaterFallProvider extends Provider {
        public DripstoneWaterFallProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createDripstoneWaterFallParticle);
        }
    }

    public static class DripstoneLavaHangProvider extends Provider {
        public DripstoneLavaHangProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createDripstoneLavaHangParticle);
        }
    }

    public static class DripstoneLavaFallProvider extends Provider {
        public DripstoneLavaFallProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createDripstoneLavaFallParticle);
        }
    }

    public static class NectarFallProvider extends Provider {
        public NectarFallProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createNectarFallParticle);
        }
    }

    public static class SporeBlossomFallProvider extends Provider {
        public SporeBlossomFallProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createSporeBlossomFallParticle);
        }
    }

    public static class ObsidianTearHangProvider extends Provider {
        public ObsidianTearHangProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createObsidianTearHangParticle);
        }
    }

    public static class ObsidianTearFallProvider extends Provider {
        public ObsidianTearFallProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createObsidianTearFallParticle);
        }
    }

    public static class ObsidianTearLandProvider extends Provider {
        public ObsidianTearLandProvider(SpriteSet sprite) {
            super(sprite, DripParticle::createObsidianTearLandParticle);
        }
    }
}
