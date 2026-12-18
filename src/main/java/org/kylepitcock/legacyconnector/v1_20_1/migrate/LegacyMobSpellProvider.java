package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpellParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * {@code SpellParticle.MobProvider} of Minecraft 1.16 to 1.20.4 (mc-classes.tsv renames it to this class): the mob effect swirl provider, which mods
 * registered for their own particle types ({@code MobProvider::new}). 1.20.5 made the effect particle take a colour option; this provider still reads
 * the colour from the speed arguments, as the old one did, and makes the same spell particle.
 */
public class LegacyMobSpellProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;

    public LegacyMobSpellProvider(SpriteSet sprite) {
        this.sprite = sprite;
    }

    @Override
    public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
            double zSpeed) {
        Particle particle = new SpellParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprite) {};
        particle.setColor((float) xSpeed, (float) ySpeed, (float) zSpeed);
        return particle;
    }
}
