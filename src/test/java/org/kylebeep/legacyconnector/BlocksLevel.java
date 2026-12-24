package org.kylebeep.legacyconnector;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A server level that is nothing but the blocks put into it; made without its constructor. */
public final class BlocksLevel extends ServerLevel implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
    /** The mixin that gives levels and entities their view slot is not applied in a unit test. */
    private Object view;
    private Map<BlockPos, BlockState> blocks;
    /** What was put into the world, in order. */
    public java.util.List<net.minecraft.world.entity.Entity> added;

    private BlocksLevel() {
        super(null, null, null, null, null, null, null, false, 0, null, false, null);
    }

    public static BlocksLevel of(Map<BlockPos, BlockState> blocks) throws ReflectiveOperationException {
        var level = Allocated.of(BlocksLevel.class);
        level.blocks = new HashMap<>(blocks);
        Allocated.set(level, net.minecraft.world.level.Level.class, "threadSafeRandom", net.minecraft.util.RandomSource.create(1)); // asked for by every sound
        level.added = new java.util.ArrayList<>();
        return level;
    }

    private net.minecraft.core.RegistryAccess registries;

    /** Also answers the time, the seed, the enabled features and the wolves' variants, which some of the game's mobs ask for when they are made. */
    public BlocksLevel withWorldData() throws ReflectiveOperationException {
        var data = (net.minecraft.world.level.storage.WritableLevelData) java.lang.reflect.Proxy.newProxyInstance(BlocksLevel.class.getClassLoader(),
                new Class<?>[] {net.minecraft.world.level.storage.ServerLevelData.class}, (p, m, a) -> m.getReturnType() == long.class ? (Object) 0L
                        : m.getReturnType() == int.class ? (Object) 0 : m.getReturnType() == boolean.class ? (Object) false : null);
        Allocated.set(this, net.minecraft.world.level.Level.class, "levelData", data);
        var wolves = new net.minecraft.core.MappedRegistry<>(net.minecraft.core.registries.Registries.WOLF_VARIANT, com.mojang.serialization.Lifecycle.stable());
        net.minecraft.core.Registry.register(wolves, net.minecraft.world.entity.animal.WolfVariants.DEFAULT, new net.minecraft.world.entity.animal.WolfVariant(
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("a"), net.minecraft.resources.ResourceLocation.withDefaultNamespace("b"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("c"), net.minecraft.core.HolderSet.empty()));
        var all = new java.util.ArrayList<net.minecraft.core.Registry<?>>();
        net.minecraft.core.registries.BuiltInRegistries.REGISTRY.forEach(all::add);
        all.add(wolves.freeze());
        registries = new net.minecraft.core.RegistryAccess.ImmutableRegistryAccess(all); // not frozen: that would close the game's registries for later tests
        return this;
    }

    @Override
    public net.minecraft.world.flag.FeatureFlagSet enabledFeatures() {
        return net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS;
    }

    /** Nobody hears it: there is no server to send it. */
    @Override
    public void playSeededSound(net.minecraft.world.entity.player.Player except, double x, double y, double z, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound,
            net.minecraft.sounds.SoundSource source, float volume, float pitch, long seed) {}

    @Override
    public void playSeededSound(net.minecraft.world.entity.player.Player except, net.minecraft.world.entity.Entity at, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound,
            net.minecraft.sounds.SoundSource source, float volume, float pitch, long seed) {}

    @Override
    public java.util.List<net.minecraft.server.level.ServerPlayer> players() {
        return java.util.List.of();
    }

    @Override
    public long getSeed() {
        return 0;
    }

    @Override
    public Object legacyconnector$slot1710() {
        return view;
    }

    @Override
    public void legacyconnector$setSlot1710(Object value) {
        view = value;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
    }

    @Override
    public boolean addFreshEntity(net.minecraft.world.entity.Entity entity) {
        return added.add(entity);
    }

    @Override
    public net.minecraft.core.RegistryAccess registryAccess() {
        return registries != null ? registries : net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasChunksAt(int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
        return true;
    }

    /** Every chunk is there: an item frame tells the comparators beside it when it is turned. */
    @Override
    public boolean hasChunk(int x, int z) {
        return true;
    }
}
