package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.brigadier.StringReader;
import com.mojang.serialization.MapCodec;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.Test;

/**
 * A 1.20.1 particle type sent its options with their own {@code writeToNetwork} and read them with the type's deserializer; some mods (AE2's energy
 * particle) answer the old {@code codec()} with null. The stream codec built from that null codec threw on the first particle packet and the server
 * dropped the player ("Failed to encode packet 'clientbound/minecraft:level_particles'").
 */
class ParticleStreamCodec1201Test {
    static final class Options implements ParticleOptions {
        final int power;

        Options(int power) {
            this.power = power;
        }

        @Override
        public ParticleType<?> getType() {
            return TYPE;
        }

        /** The 1.20.1 method the options class still declares (translated mods keep it). */
        public void writeToNetwork(FriendlyByteBuf buf) {
            buf.writeVarInt(power);
            buf.writeUtf("lc");
        }
    }

    static final LegacyParticleDeserializer<Options> DESERIALIZER = new LegacyParticleDeserializer<>() {
        @Override
        public Options fromCommand(ParticleType<Options> type, StringReader reader) {
            return new Options(0);
        }

        @Override
        public Options fromNetwork(ParticleType<Options> type, FriendlyByteBuf buffer) {
            Options o = new Options(buffer.readVarInt());
            assertEquals("lc", buffer.readUtf());
            return o;
        }
    };

    static final class Type extends ParticleType<Options> {
        Type() {
            super(false);
        }

        @Override
        public MapCodec<Options> codec() {
            return null;
        }

        @Override
        @SuppressWarnings("unchecked")
        public StreamCodec<? super RegistryFriendlyByteBuf, Options> streamCodec() {
            // as the self: bridge answers it for a mod's type whose old codec() is null
            return ApiCompat.legacyParticleStreamCodec(this, null, ApiCompat.noDeserializer(this));
        }
    }

    static final Type TYPE = new Type();

    static {
        ApiCompat.rememberParticleDeserializer(TYPE, DESERIALIZER);
    }

    @Test
    void optionsGoOverTheWireWithTheirOwnWriterAndTheTypesDeserializer() {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            TYPE.streamCodec().encode(buf, new Options(42));
            Options back = TYPE.streamCodec().decode(buf);
            assertEquals(42, back.power);
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test
    void getDeserializerAnswersTheModsOwn() {
        assertSame(DESERIALIZER, ApiCompat.noDeserializer(TYPE));
    }
}
