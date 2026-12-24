package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import legacyconnector.v1_12_2.net.minecraft.client.particle.Particle;
import legacyconnector.v1_12_2.net.minecraft.client.particle.ParticleManager;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/** {@code EffectRenderer.fxLayers} of 1.8.9 was an array of plain lists: a mod may replace and sort what is in one. */
class ParticleLayers189Test {
    private static final class Spark extends Particle {
        int number;

        Spark() {
            super(null, 0, 0, 0);
        }
    }

    private static Spark spark(int number) throws ReflectiveOperationException {
        Spark s = Allocated.of(Spark.class);
        s.number = number;
        return s;
    }

    @Test void aParticleTakesAnothersPlaceAndTheListIsSorted() throws Exception {
        var manager = Allocated.of(ParticleManager.class);
        for (String queue : new String[] {"particles", "queue"}) Allocated.set(manager, ParticleManager.class, queue, new java.util.ArrayDeque<Particle>());
        Allocated.set(manager, ParticleManager.class, "particleEmitters", new java.util.LinkedList<>());
        var layer = Client189.fxLayers(manager)[0][0];
        Spark one = spark(1), two = spark(2), three = spark(3);
        layer.add(three);
        layer.add(one);
        assertSame(three, layer.set(0, two));
        assertFalse(three.isAlive());
        assertTrue(two.isAlive());
        layer.sort(Comparator.comparingInt(p -> ((Spark) p).number));
        assertEquals(java.util.List.of(one, two), layer);
        assertTrue(one.isAlive() && two.isAlive()); // sorting takes none out
    }
}
