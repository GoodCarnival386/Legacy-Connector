package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Lifecycle;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Forward stage C (1.19.2 -> 1.20.1): common (both sides) members whose shape 1.19.3 and later changed, found by the offline probe of a 1.19.2 pack
 * (rows: forward/1.19.2/mc-calls.tsv, mc-fields.tsv). Each helper does what the 1.19.2 member did, with the 1.21.1 API.
 */
public final class Common1192 {
    private Common1192() {}

    // ---- nbt, text, effects --------------------------------------------------------------------------------------------------

    /** {@code NbtUtils.readBlockState(tag)}: 1.19.3 added the block lookup; the game's block registry, as 1.19.2 read it. */
    public static BlockState readBlockState(CompoundTag tag) {
        return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag);
    }

    /** {@code new TranslatableContents(key)}: no fallback, no arguments. */
    public static TranslatableContents translatable(String key) {
        return new TranslatableContents(key, null, TranslatableContents.NO_ARGS);
    }

    /** {@code new TranslatableContents(key, args)}: no fallback. */
    public static TranslatableContents translatable(String key, Object[] args) {
        return new TranslatableContents(key, null, args);
    }

    /** {@code MobEffectUtil.formatDuration(effect, factor)}: 1.19.2 answered the text ("1:30", "**:**"); the game's normal 20 ticks a second. */
    public static String formatDuration(MobEffectInstance effect, float factor) {
        return MobEffectUtil.formatDuration(effect, factor, 20.0F).getString();
    }

    // ---- math ------------------------------------------------------------------------------------------------------------------

    /** {@code Mth.fastInvSqrt(float)} (gone): the inverse square root. */
    public static float fastInvSqrt(float value) {
        return Mth.invSqrt(value);
    }

    /** {@code Mth.fastFloor(double)} (gone): the floor. */
    public static int fastFloor(double value) {
        return Mth.floor(value);
    }

    /** {@code Direction.fromNormal(x, y, z)}: renamed {@code fromDelta}. */
    public static Direction fromNormal(int x, int y, int z) {
        return Direction.fromDelta(x, y, z);
    }

    /** {@code Direction.fromNormal(BlockPos)}: the direction of a unit offset, or null. */
    public static Direction fromNormal(BlockPos normal) {
        return Direction.fromDelta(normal.getX(), normal.getY(), normal.getZ());
    }

    // ---- sounds ------------------------------------------------------------------------------------------------------------------

    /** {@code NoteBlockInstrument.getSoundEvent()}: a holder since 1.19.3. */
    public static SoundEvent instrumentSound(NoteBlockInstrument instrument) {
        return instrument.getSoundEvent().value();
    }

    /** {@code new ClientboundSoundPacket(sound, source, x, y, z, volume, pitch, seed)}: the packet takes the sound's holder. */
    public static ClientboundSoundPacket soundPacket(SoundEvent sound, SoundSource source, double x, double y, double z, float volume, float pitch, long seed) {
        return new ClientboundSoundPacket(Sounds1192.holder(sound), source, x, y, z, volume, pitch, seed);
    }

    // ---- entities ------------------------------------------------------------------------------------------------------------------

    /** {@code new ClientboundAddEntityPacket(entity)}: the entity at its own position, no extra data. */
    public static ClientboundAddEntityPacket addEntityPacket(Entity entity) {
        return new ClientboundAddEntityPacket(entity, 0, entity.blockPosition());
    }

    /** {@code new ClientboundAddEntityPacket(entity, data)}. */
    public static ClientboundAddEntityPacket addEntityPacket(Entity entity, int data) {
        return new ClientboundAddEntityPacket(entity, data, entity.blockPosition());
    }

    // ---- commands ------------------------------------------------------------------------------------------------------------------

    /** {@code BlockStateParser.parseForBlock(Registry<Block>, reader, allowNbt)}: the registry's lookup. */
    public static BlockStateParser.BlockResult parseForBlock(Registry<Block> blocks, StringReader reader, boolean allowNbt) throws CommandSyntaxException {
        return BlockStateParser.parseForBlock(blocks.asLookup(), reader, allowNbt);
    }

    public static BlockStateParser.BlockResult parseForBlock(Registry<Block> blocks, String input, boolean allowNbt) throws CommandSyntaxException {
        return BlockStateParser.parseForBlock(blocks.asLookup(), input, allowNbt);
    }

    public static Either<BlockStateParser.BlockResult, BlockStateParser.TagResult> parseForTesting(Registry<Block> blocks, StringReader reader, boolean allowNbt)
            throws CommandSyntaxException {
        return BlockStateParser.parseForTesting(blocks.asLookup(), reader, allowNbt);
    }

    public static Either<BlockStateParser.BlockResult, BlockStateParser.TagResult> parseForTesting(Registry<Block> blocks, String input, boolean allowNbt)
            throws CommandSyntaxException {
        return BlockStateParser.parseForTesting(blocks.asLookup(), input, allowNbt);
    }

    /** {@code new CommandBuildContext(registryAccess)}: every feature enabled, as 1.19.2 had no feature flags. */
    public static CommandBuildContext commandBuildContext(RegistryAccess access) {
        return CommandBuildContext.simple(access, FeatureFlags.REGISTRY.allFlags());
    }

    // ---- registries and world generation ---------------------------------------------------------------------------------------------

    /** {@code RegistryAccess.BUILTIN}: the built-in registries (the world's once one is loaded), see {@link BuiltinRegistries1192#access()}. */
    public static Supplier<RegistryAccess.Frozen> builtinAccess() {
        return () -> (RegistryAccess.Frozen) BuiltinRegistries1192.access();
    }

    private static final java.util.Set<ResourceKey<?>> LATE_ROOT_ENTRIES = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * {@code WritableRegistry.register(key, value, lifecycle)}: the lifecycle as registration info. 1.18.2 never froze the root registry, so a mod could
     * add a registry of its own to it at any time (Repurposed Structures does when a class first loads at server start); 1.21.1 freezes it after loading
     * and syncs it to clients. A late entry for the frozen root stays outside it: the mod gets a holder of its own object (logged once per key); a lookup of
     * the key in the root does not find it. Any other frozen registry throws as before.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> Holder<T> register(WritableRegistry<T> registry, ResourceKey<T> key, T value, Lifecycle lifecycle) {
        if ((Object) registry == net.minecraft.core.registries.BuiltInRegistries.REGISTRY && registry instanceof net.minecraft.core.MappedRegistry<T> mapped
                && mapped.frozen) {
            if (LATE_ROOT_ENTRIES.add(key)) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/Registry").warn("A legacy mod added registry {} to the root registry after it was frozen "
                        + "(1.18.2 allowed that); the mod keeps its own registry, the root registry does not list it", key.location());
            }
            return Holder.direct(value);
        }
        return registry.register(key, value, new RegistrationInfo(Optional.empty(), lifecycle));
    }

    /** {@code new NoiseBasedChunkGenerator(structureSets, noises, biomeSource, settings)}: the generator needs only the last two since 1.19.3. */
    public static NoiseBasedChunkGenerator noiseGenerator(Registry<?> structureSets, Registry<?> noises, BiomeSource biomeSource,
            Holder<NoiseGeneratorSettings> settings) {
        return new NoiseBasedChunkGenerator(biomeSource, settings);
    }

    /** {@code StructureTemplatePool.getFallback()}: the fallback pool's id (a holder since 1.19.3); {@code minecraft:empty} for an unregistered one. */
    public static ResourceLocation poolFallback(StructureTemplatePool pool) {
        return pool.getFallback().unwrapKey().map(ResourceKey::location).orElse(ResourceLocation.withDefaultNamespace("empty"));
    }

    /** {@code StructureTemplate.load(tag)}: the game's block registry, as 1.19.2 read it. */
    public static void loadTemplate(StructureTemplate template, CompoundTag tag) {
        template.load(BuiltInRegistries.BLOCK.asLookup(), tag);
    }
}
