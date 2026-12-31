package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Lifecycle;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.world.Generators1165;
import org.kylebeep.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Common1192;
import org.kylebeep.legacyconnector.v1_20_1.migrate.EntityCompat;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MiscCompat;
import org.kylebeep.legacyconnector.v1_20_1.migrate.Round11Compat;

/** What a mod's deferred register puts into a registry that held codecs in 1.20.1 and holds map codecs in 1.21.1. */
class DeferredCodec1201Test {
    private static final MapCodec<String> RECORD = Codec.STRING.fieldOf("biome");

    /** A codec written by hand is no view of a map codec: put in as it was, every world preset and dimension with the generator failed on a cast. */
    @Test
    void aCodecWrittenByHandGoesInAsTheMapCodecItsObjectAnswers() {
        Codec<String> byHand = Codec.of(RECORD.codec(), RECORD.codec());
        for (var key : List.of(Registries.CHUNK_GENERATOR, Registries.BIOME_SOURCE, Registries.MATERIAL_RULE, Registries.DENSITY_FUNCTION_TYPE)) {
            assertSame(EntityCompat.toMapCodec(byHand), ForgeApi1201.deferredValue(key, byHand), key.toString());
            assertSame(RECORD, ForgeApi1201.deferredValue(key, RECORD.codec()), key.toString());
        }
    }

    /** Any other registry keeps the object the mod registered. */
    @Test
    void otherRegistriesKeepTheCodec() {
        Codec<String> byHand = Codec.of(RECORD.codec(), RECORD.codec());
        assertSame(byHand, ForgeApi1201.deferredValue(Registries.ITEM, byHand));
    }

    /** Registries of map codecs that 1.20.1 and Forge 47 did not have: no old mod registers into them. */
    private static final Set<String> NEW_SINCE = Set.of("BLOCK_TYPE", "POOL_ALIAS_BINDING", "ENTITY_SUB_PREDICATE_TYPE", "ENCHANTMENT_LEVEL_BASED_VALUE_TYPE",
            "ENCHANTMENT_ENTITY_EFFECT_TYPE", "ENCHANTMENT_LOCATION_BASED_EFFECT_TYPE", "ENCHANTMENT_VALUE_EFFECT_TYPE", "ENCHANTMENT_PROVIDER_TYPE",
            "CONDITION_CODECS");

    /** The value type of a {@code ResourceKey<Registry<V>>} field, or null. */
    private static Type valueType(Field f) {
        if (f.getType() != ResourceKey.class || !(f.getGenericType() instanceof ParameterizedType key)) return null;
        return key.getActualTypeArguments()[0] instanceof ParameterizedType registry && registry.getRawType() == Registry.class
                ? registry.getActualTypeArguments()[0] : null;
    }

    private static Class<?> raw(Type t) {
        return t instanceof ParameterizedType p ? (Class<?>) p.getRawType() : t instanceof Class<?> c ? c : null;
    }

    /** Every registry of map codecs the game and NeoForge have is converted into, or did not exist in 1.20.1. */
    @Test
    void everyRegistryOfMapCodecsIsKnown() throws Exception {
        Codec<String> byHand = Codec.of(RECORD.codec(), RECORD.codec());
        Set<String> missing = new TreeSet<>();
        int converted = 0;
        for (Class<?> holder : List.of(Registries.class, NeoForgeRegistries.Keys.class)) {
            for (Field f : holder.getFields()) {
                if (raw(valueType(f)) != MapCodec.class || NEW_SINCE.contains(f.getName())) continue;
                if (ForgeApi1201.deferredValue((ResourceKey<?>) f.get(null), byHand) instanceof MapCodec<?>) converted++;
                else missing.add(f.getName());
            }
        }
        assertEquals(Set.of(), missing);
        assertEquals(8, converted);
    }

    /** Every registry whose entries answer a map codec from {@code codec()}: a mod's own class of that type gets the 1.21.1 method. */
    @Test
    void everyTypeWithACodecIsBridged() throws Exception {
        String rows = Files.readString(Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mc-bridges.tsv"));
        Set<String> missing = new TreeSet<>();
        for (Field f : Registries.class.getFields()) {
            Class<?> type = raw(valueType(f));
            // a record or final class is made with its codec (mc-calls.tsv), never extended; recipe serializers have their own pass
            if (type == null || java.lang.reflect.Modifier.isFinal(type.getModifiers()) || type == net.minecraft.world.item.crafting.RecipeSerializer.class) continue;
            try {
                if (type.getMethod("codec").getReturnType() != MapCodec.class) continue;
            } catch (NoSuchMethodException e) {
                continue;
            }
            String row = type.getName().replace('.', '/') + "\tcodec\t()Lcom/mojang/serialization/Codec;\tcodec\t()Lcom/mojang/serialization/MapCodec;";
            if (!rows.contains(row)) missing.add(type.getName());
        }
        // made with its codec in 1.20.1 too, its codec() was private
        missing.remove("net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType");
        missing.remove("net.minecraft.world.item.enchantment.providers.EnchantmentProvider");   // new in 1.21
        assertEquals(Set.of(), missing);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static MappedRegistry generators() {
        return new MappedRegistry(Registries.CHUNK_GENERATOR, Lifecycle.stable());
    }

    /** The registry's own methods, as each version's calls arrive: the entry is the map codec, whichever way it came. */
    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void directRegistrationStoresTheMapCodec() {
        Codec<String> byHand = Codec.of(RECORD.codec(), RECORD.codec());
        ResourceLocation id = ResourceLocation.parse("test:relief");
        ResourceKey key = ResourceKey.create((ResourceKey) Registries.CHUNK_GENERATOR, id);
        List<java.util.function.Consumer<MappedRegistry>> ways = List.of(
                r -> Round11Compat.register(r, key, byHand, Lifecycle.stable()),
                r -> Common1192.register(r, key, byHand, Lifecycle.stable()),
                r -> Generators1165.register(r, key, byHand, Lifecycle.stable()),
                r -> BuiltinRegistries1192.register((Registry) r, key, byHand),
                r -> MiscCompat.registerLate((Registry) r, id, byHand),
                r -> MiscCompat.registerForHolder((Registry) r, id, byHand),
                r -> MiscCompat.registerForHolder((Registry) r, key, byHand));
        for (int i = 0; i < ways.size(); i++) {
            MappedRegistry registry = generators();
            ways.get(i).accept(registry);
            assertSame(EntityCompat.toMapCodec(byHand), registry.get(id), "way " + i);
        }
    }

    /** A position source type of a mod: saved with its codec, sent with its own reader and writer. */
    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void aPositionSourceTypeKeepsItsReaderAndWriter() {
        var source = new net.minecraft.world.level.gameevent.BlockPositionSource(new net.minecraft.core.BlockPos(1, 2, 3));
        Codec<?> codec = Codec.unit(source);
        var type = new org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPositionSourceType() {
            @Override
            public Codec<?> codec() {
                return codec;
            }

            @Override
            public net.minecraft.world.level.gameevent.PositionSource read(net.minecraft.network.FriendlyByteBuf buf) {
                return buf.readInt() == 77 ? source : null;
            }

            @Override
            public void write(net.minecraft.network.FriendlyByteBuf buf, net.minecraft.world.level.gameevent.PositionSource s) {
                buf.writeInt(77);
            }
        };
        assertSame(EntityCompat.toMapCodec(codec), org.kylebeep.legacyconnector.v1_20_1.migrate.LateGaps1201.positionSourceMapCodec(type));
        var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        var stream = org.kylebeep.legacyconnector.v1_20_1.migrate.LateGaps1201.positionSourceStreamCodec(type);
        stream.encode(buf, source);
        assertEquals(4, buf.readableBytes());
        assertSame(source, stream.decode(buf));
        assertTrue(!buf.isReadable());
    }
}
