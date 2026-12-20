package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.horse.AbstractHorse;

/**
 * 1.18.2's {@code AbstractHorse.generateRandomMaxHealth()}, {@code generateRandomJumpStrength()} and {@code generateRandomSpeed()}: instance methods on the
 * horse's own random, which 1.19 gave a {@code RandomSource} argument and 1.20.5 made static over a supplier. Mod entities that extend a horse call them
 * to roll their stats (Pixelmon 9's base entity); the rolls are 1.18.2's.
 */
public final class Horses1182 {
    private Horses1182() {
    }

    public static float generateRandomMaxHealth(AbstractHorse horse) {
        RandomSource r = horse.getRandom();
        return 15.0F + r.nextInt(8) + r.nextInt(9);
    }

    public static double generateRandomJumpStrength(AbstractHorse horse) {
        RandomSource r = horse.getRandom();
        return 0.4F + r.nextDouble() * 0.2 + r.nextDouble() * 0.2 + r.nextDouble() * 0.2;
    }

    public static double generateRandomSpeed(AbstractHorse horse) {
        RandomSource r = horse.getRandom();
        return (0.45F + r.nextDouble() * 0.3 + r.nextDouble() * 0.3 + r.nextDouble() * 0.3) * 0.25;
    }
}
