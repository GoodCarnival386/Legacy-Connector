package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.MapCodec;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.CommonPlayerSpawnInfo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.VanillaPackResources;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Members of Minecraft 1.15 / Forge 31 that 1.16 removed (stage A0, {@code forward/1.15.2/mc-calls.tsv}, batch 12); client ones are in {@link RemovedClient1152}. */
public final class Removed1152 {
    private Removed1152() {}

    // ------------------------------------------------------------------ blocks

    private static volatile Constructor<BlockSnapshot> snapshot;

    /** Forge 31's public {@code new BlockSnapshot(level, pos, state)}: a snapshot that holds the given state, which need not be the one in the level. */
    public static BlockSnapshot newSnapshot(LevelAccessor accessor, BlockPos pos, BlockState state) {
        return newSnapshot(accessor, pos, state, null, Block.UPDATE_ALL);
    }

    public static BlockSnapshot newSnapshot(LevelAccessor accessor, BlockPos pos, BlockState state, CompoundTag tag) {
        return newSnapshot(accessor, pos, state, tag, Block.UPDATE_ALL);
    }

    public static BlockSnapshot newSnapshot(LevelAccessor accessor, BlockPos pos, BlockState state, int flags) {
        return newSnapshot(accessor, pos, state, null, flags);
    }

    private static BlockSnapshot newSnapshot(LevelAccessor accessor, BlockPos pos, BlockState state, CompoundTag tag, int flags) {
        Level level = accessor instanceof Level l ? l : Misc1152.level(accessor);
        try {
            Constructor<BlockSnapshot> c = snapshot;
            if (c == null) {
                c = BlockSnapshot.class.getDeclaredConstructor(ResourceKey.class, LevelAccessor.class, BlockPos.class, BlockState.class, CompoundTag.class, int.class);
                c.setAccessible(true);
                snapshot = c;
            }
            return c.newInstance(level.dimension(), accessor, pos.immutable(), state, tag, flags);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("BlockSnapshot has no (level, pos, state) constructor", e);
        }
    }

    /** Bridge argument: 1.15's {@code getExplosionResistance} took a level reader; the game asks with its level. */
    public static LevelReader reader(BlockGetter level) {
        return level instanceof LevelReader r ? r : null;
    }

    /** Bridge argument: Forge 31's exploder, the entity that exploded (Forge 36 dropped it: the explosion knows it). */
    public static Entity exploder(Explosion explosion) {
        return explosion == null ? null : explosion.getDirectSourceEntity();
    }

    /** 1.15's {@code OreConfiguration.Predicates.getPredicate()} (a rule test here): whether the ore replaces the state. */
    public static Predicate<BlockState> predicate(RuleTest test) {
        RandomSource random = RandomSource.create();
        return state -> state != null && test.test(state, random);
    }

    /** {@code =args} token: the third argument 1.16 gave {@code new BlockState(block, values)}. A state a mod builds itself is not saved through it. */
    public static MapCodec<BlockState> noStateCodec() {
        return MapCodec.unit(() -> null);
    }

    private static final Map<String, Set<Block>> TOOL_BLOCKS = new ConcurrentHashMap<>();

    /** 1.15's {@code AxeItem.DIGGABLES}: one set per game that mods read and add to. */
    public static Set<Block> axeBlocks() {
        return toolBlocks("mineable/axe");
    }

    /** {@code ShovelItem.DIGGABLES} (1.15 and 1.16). */
    public static Set<Block> shovelBlocks() {
        return toolBlocks("mineable/shovel");
    }

    /** {@code PickaxeItem.DIGGABLES} (1.15 and 1.16). */
    public static Set<Block> pickaxeBlocks() {
        return toolBlocks("mineable/pickaxe");
    }

    /**
     * The blocks of a vanilla tool tag, read from the game's own data: items are built before tags are bound, and a digger a mod builds from the set
     * ({@code Harvest1165.diggerBlocks}) writes a tag of its members.
     */
    private static Set<Block> toolBlocks(String tag) {
        return TOOL_BLOCKS.computeIfAbsent(tag, t -> {
            Set<Block> out = new LinkedHashSet<>();
            try (VanillaPackResources pack = ServerPacksSource.createVanillaPackSource()) {
                addTag(pack, ResourceLocation.withDefaultNamespace(t), out, new HashSet<>());
            } catch (IOException e) {
                throw new IllegalStateException("The game's block tag " + t + " could not be read", e);
            }
            return out;
        });
    }

    private static void addTag(VanillaPackResources pack, ResourceLocation tag, Set<Block> out, Set<ResourceLocation> seen) throws IOException {
        if (!seen.add(tag)) return;
        IoSupplier<InputStream> file = pack.getResource(PackType.SERVER_DATA, tag.withPath(p -> "tags/block/" + p + ".json"));
        if (file == null) return;
        JsonArray values;
        try (Reader in = new InputStreamReader(file.get(), StandardCharsets.UTF_8)) {
            values = JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("values");
        }
        for (JsonElement value : values) {
            String id = value instanceof JsonObject o ? o.get("id").getAsString() : value.getAsString();
            if (id.startsWith("#")) addTag(pack, ResourceLocation.parse(id.substring(1)), out, seen);
            else BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).ifPresent(out::add);
        }
    }

    // ------------------------------------------------------------------ levels

    /** 1.15's respawn packet named the dimension, the world type and the game type; the rest comes from the running server's level. */
    public static ClientboundRespawnPacket respawnPacket(LegacyDimensionType1152 type, long seed, LegacyLevelType1152 levelType, GameType gameType) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        ServerLevel level = server == null ? null : server.getLevel(type.key());
        if (level == null) throw new IllegalStateException("No running server has the dimension " + type.getRegistryName());
        return new ClientboundRespawnPacket(new CommonPlayerSpawnInfo(level.dimensionTypeRegistration(), type.key(), seed, gameType, null,
                levelType == LegacyLevelType1152.DEBUG_ALL_BLOCK_STATES, levelType == LegacyLevelType1152.FLAT, java.util.Optional.empty(), 0), (byte) 0);
    }

    /** {@code path.getNodes()}: 1.16 kept the list to itself. */
    public static List<net.minecraft.world.level.pathfinder.Node> pathNodes(net.minecraft.world.level.pathfinder.Path path) {
        List<net.minecraft.world.level.pathfinder.Node> out = new java.util.ArrayList<>(path.getNodeCount());
        for (int i = 0; i < path.getNodeCount(); i++) out.add(path.getNode(i));
        return out;
    }

    /** {@code =args} token: the flame of {@code new TorchBlock(properties)} (1.15's torches all had vanilla's). */
    public static net.minecraft.core.particles.SimpleParticleType flame() {
        return net.minecraft.core.particles.ParticleTypes.FLAME;
    }

    /** 1.15's {@code mob.shootProjectile(target, crossbow, projectile, angle)}: 1.16's {@code shootCrossbowProjectile}. */
    public static void shootProjectile(net.minecraft.world.entity.monster.CrossbowAttackMob mob, net.minecraft.world.entity.LivingEntity target,
            net.minecraft.world.item.ItemStack crossbow, net.minecraft.world.entity.projectile.Projectile projectile, float angle) {
        org.kylepitcock.legacyconnector.v1_20_1.migrate.Round13Compat.shootCrossbowProjectile(mob, target, crossbow, projectile, angle);
    }
}
