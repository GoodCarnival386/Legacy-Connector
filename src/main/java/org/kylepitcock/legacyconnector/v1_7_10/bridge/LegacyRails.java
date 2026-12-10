package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import javax.annotation.Nullable;
import legacyconnector.v1_7_10.net.minecraft.block.BlockRailBase;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityMinecart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.kylepitcock.legacyconnector.core.registry.LegacyRegistrar;
import org.kylepitcock.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;
import org.kylepitcock.legacyconnector.v1_7_10.adapter.LegacyRailProxy;

/**
 * Mods' tracks (legacy {@code BlockRailBase} subclasses) as rails for 1.21's minecarts. The tracks stay hosted like every legacy block (their own
 * placement, shape solving, drops and rendering); a minecart's movement sees them through {@link LegacyRailProxy}, which answers from the legacy
 * rail, so carts follow the track's shape, keep its speed limit and run its pass callback (boosters, detectors, launchers).
 */
public final class LegacyRails {
    private LegacyRails() {
    }

    private static volatile LegacyRailProxy proxy;

    /** Registers the proxy once, while blocks are being registered (called when the first legacy track is). */
    static void ensureProxy() {
        if (proxy != null) return;
        synchronized (LegacyRails.class) {
            if (proxy != null) return;
            var made = new LegacyRailProxy(BlockBehaviour.Properties.of().noCollission().instabreak().noLootTable());
            LegacyRegistrar.register(BuiltInRegistries.BLOCK, ResourceLocation.fromNamespaceAndPath("legacyconnector", "legacy_track"),
                    (net.minecraft.world.level.block.Block) made);
            proxy = made;
        }
    }

    /** The legacy track a state is (a hosted legacy BlockRailBase that is not already a modern rail), or null. */
    @Nullable
    public static BlockRailBase track(BlockState state) {
        if (proxy == null || !(state.getBlock() instanceof LegacyBlockAdapter) || state.getBlock() instanceof BaseRailBlock) return null;
        return BlockBridge.legacyBlock(state) instanceof BlockRailBase rail ? rail : null;
    }

    public static boolean isTrack(BlockState state) {
        return track(state) != null;
    }

    /** The block a minecart's movement should see for a state: the proxy for a legacy track, else the state's own block. */
    public static net.minecraft.world.level.block.Block railBlock(BlockState state) {
        return isTrack(state) ? proxy : state.getBlock();
    }

    @Nullable
    private static EntityMinecart cart(@Nullable AbstractMinecart cart) {
        return cart != null && EntityBridge.wrap(cart) instanceof EntityMinecart legacy ? legacy : null;
    }

    public static RailShape shape(BlockState state, BlockGetter level, BlockPos pos, @Nullable AbstractMinecart cart) {
        BlockRailBase rail = track(state);
        int meta = BlockBridge.legacyMeta(state);
        if (rail != null) {
            meta = rail.isPowered() ? meta & 7 : meta;
            if (level instanceof LevelAccessor accessor) {
                try {
                    meta = rail.getBasicRailMetadata(legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(accessor), cart(cart), pos.getX(), pos.getY(), pos.getZ());
                } catch (RuntimeException | LinkageError e) {
                    // the stored shape
                }
            }
        }
        RailShape[] shapes = RailShape.values(); // 1.7.10's track metadata 0-9 is RailShape's order
        return meta >= 0 && meta < shapes.length ? shapes[meta] : RailShape.NORTH_SOUTH;
    }

    public static float maxSpeed(BlockState state, Level level, BlockPos pos, AbstractMinecart cart) {
        BlockRailBase rail = track(state);
        if (rail == null) return 0.4F;
        try {
            return rail.getRailMaxSpeed(legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level), cart(cart), pos.getX(), pos.getY(), pos.getZ());
        } catch (RuntimeException | LinkageError e) {
            return 0.4F;
        }
    }

    public static void pass(BlockState state, Level level, BlockPos pos, AbstractMinecart cart) {
        BlockRailBase rail = track(state);
        if (rail == null) return;
        try {
            rail.onMinecartPass(legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level), cart(cart), pos.getX(), pos.getY(), pos.getZ());
        } catch (RuntimeException | LinkageError e) {
            // a failing callback leaves the cart as it is
        }
    }

    /** {@link CoremodSitesWorld#RAIL_POWERED} / {@code RAIL_DEPOWERED}: the cart's "boost" or "brake" flag after coremod hooks. */
    public static boolean railFlag(CoremodSites.Site site, AbstractMinecart cart, BlockPos pos, BlockState state, boolean flag) {
        if (!site.active() || cart.level().isClientSide) return flag;
        Object legacyCart = EntityBridge.wrap(cart);
        Object block = BlockBridge.legacyBlock(state);
        if (legacyCart == null || block == null) return flag;
        Object[] a = site.answer(legacyCart, pos.getX(), pos.getY(), pos.getZ(), block, flag);
        return a != null && a[0] instanceof Boolean b ? b : flag;
    }
}
