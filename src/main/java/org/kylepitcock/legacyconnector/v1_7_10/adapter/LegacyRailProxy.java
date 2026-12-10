package org.kylepitcock.legacyconnector.v1_7_10.adapter;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.LegacyRails;

/**
 * The rail a minecart sees on a mod's track (a legacy {@code BlockRailBase} hosted by {@link LegacyBlockAdapter}). The cart's own 1.21 movement asks
 * it for the track's shape, top speed and the pass callback, which it answers from the legacy rail at that position (Forge's
 * {@code getBasicRailMetadata}, {@code getRailMaxSpeed}, {@code onMinecartPass}). Never placed in a world: one registered instance.
 */
public final class LegacyRailProxy extends BaseRailBlock {
    public static final MapCodec<LegacyRailProxy> CODEC = simpleCodec(p -> new LegacyRailProxy(p));

    public LegacyRailProxy(Properties properties) {
        super(false, properties);
        registerDefaultState(stateDefinition.any().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends BaseRailBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RailBlock.SHAPE, WATERLOGGED);
    }

    @Override
    public Property<RailShape> getShapeProperty() {
        return RailBlock.SHAPE;
    }

    @Override
    public RailShape getRailDirection(BlockState state, BlockGetter level, BlockPos pos, @Nullable AbstractMinecart cart) {
        return LegacyRails.shape(state, level, pos, cart);
    }

    @Override
    public float getRailMaxSpeed(BlockState state, Level level, BlockPos pos, AbstractMinecart cart) {
        return LegacyRails.maxSpeed(state, level, pos, cart);
    }

    @Override
    public void onMinecartPass(BlockState state, Level level, BlockPos pos, AbstractMinecart cart) {
        LegacyRails.pass(state, level, pos, cart);
    }
}
