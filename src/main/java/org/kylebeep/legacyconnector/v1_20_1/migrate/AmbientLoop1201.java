package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Field;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;

/**
 * A biome's ambient loop sound as 1.20.1 code knows it, an {@code Optional<SoundEvent>}: 1.21.1 holds the sound's {@code Holder} in an {@code Optional} of the same
 * erased type, so a mod that used the value failed with a {@code ClassCastException} (its own cast) and one that wrote a plain sound broke the game's.
 */
public final class AmbientLoop1201 {
    private AmbientLoop1201() {}

    private static volatile Field builderSound;

    private static Optional<SoundEvent> plain(Optional<Holder<SoundEvent>> sound) {
        return sound.map(Holder::value);
    }

    /** {@code Biome.getAmbientLoop()}. */
    public static Optional<SoundEvent> of(Biome biome) {
        return plain(biome.getAmbientLoop());
    }

    /** {@code effects.ambientLoopSoundEvent} read through an access transformer. */
    public static Optional<SoundEvent> of(BiomeSpecialEffects effects) {
        return plain(effects.getAmbientLoopSoundEvent());
    }

    /** {@code builder.ambientLoopSoundEvent} read through an access transformer. */
    @SuppressWarnings("unchecked")
    public static Optional<SoundEvent> of(BiomeSpecialEffects.Builder builder) {
        try {
            return plain((Optional<Holder<SoundEvent>>) field().get(builder));
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** {@code builder.ambientLoopSoundEvent = sound}. */
    public static void set(BiomeSpecialEffects.Builder builder, Optional<?> sound) {
        Optional<?> held = sound.map(value -> value instanceof SoundEvent event ? BuiltInRegistries.SOUND_EVENT.wrapAsHolder(event) : value);
        try {
            field().set(builder, held);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Field field() {
        Field field = builderSound;
        if (field == null) {
            try {
                field = BiomeSpecialEffects.Builder.class.getDeclaredField("ambientLoopSoundEvent");
            } catch (NoSuchFieldException e) {
                throw new IllegalStateException(e);
            }
            field.setAccessible(true);
            builderSound = field;
        }
        return field;
    }
}
