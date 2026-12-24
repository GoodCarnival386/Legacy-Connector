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

    /** A swap puts each into the other's place, one after the other: both live on, and neither is in the queue twice. */
    @Test void aNewOrderLosesNoParticle() throws Exception {
        var manager = Allocated.of(ParticleManager.class);
        for (String queue : new String[] {"particles", "queue"}) Allocated.set(manager, ParticleManager.class, queue, new java.util.ArrayDeque<Particle>());
        Allocated.set(manager, ParticleManager.class, "particleEmitters", new java.util.LinkedList<>());
        var layer = Client189.fxLayers(manager)[0][0];
        for (int i = 0; i < 6; i++) layer.add(spark(i));
        var all = new java.util.ArrayList<>(layer);
        java.util.Collections.swap(layer, 0, 1);
        java.util.Collections.reverse(layer);
        java.util.Collections.shuffle(layer, new java.util.Random(5));
        layer.add(0, layer.remove(3));
        assertEquals(6, layer.size());
        for (Particle p : all) {
            assertTrue(p.isAlive());
            assertTrue(manager.mcc$holds(p));
        }
        var f = ParticleManager.class.getDeclaredField("queue");
        f.setAccessible(true);
        assertEquals(6, ((java.util.Collection<?>) f.get(manager)).size());
        layer.remove(2);
        assertEquals(1, all.stream().filter(p -> !p.isAlive()).count());
    }
}
