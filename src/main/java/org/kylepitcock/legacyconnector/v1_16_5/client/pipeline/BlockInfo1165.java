package org.kylepitcock.legacyconnector.v1_16_5.client.pipeline;

import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Forge 36's {@code BlockInfo}: the block a vertex lighter lights (level, position, state), its tint colours, its offset and its flat light (the packed
 * light of the block and of its six neighbours, {@link #updateFlatLighting}). The lighters light with NeoForge's quad lighters, which compute the light
 * themselves ({@link VertexLighterFlat1165}); the smooth-light matrix Forge 36 kept here lives in NeoForge's {@code SmoothQuadLighter}.
 */
public class BlockInfo1165 {
    private static final Direction[] SIDES = Direction.values();
    private final BlockColors colors;
    private BlockAndTintGetter world;
    private BlockState state;
    private BlockPos blockPos;
    private int cachedTint = -1;
    private int cachedMultiplier = -1;
    private float shx, shy, shz;
    /** Forge 36's packed light: the block's own at 0, the neighbour on each side at {@code side.ordinal() + 1}. */
    private final int[] packed = new int[7];
    private boolean full;

    public BlockInfo1165(BlockColors colors) {
        this.colors = colors;
    }

    public int getColorMultiplier(int tint) {
        if (cachedTint == tint) return cachedMultiplier;
        cachedTint = tint;
        cachedMultiplier = colors == null || state == null ? -1 : colors.getColor(state, world, blockPos, tint);
        return cachedMultiplier;
    }

    public void updateShift() {
        if (state == null || world == null || blockPos == null) {
            shx = shy = shz = 0;
            return;
        }
        var offset = state.getOffset(world, blockPos);
        shx = (float) offset.x;
        shy = (float) offset.y;
        shz = (float) offset.z;
    }

    public void setWorld(BlockAndTintGetter world) {
        this.world = world;
        cachedTint = -1;
        cachedMultiplier = -1;
    }

    public void setState(BlockState state) {
        this.state = state;
        cachedTint = -1;
        cachedMultiplier = -1;
    }

    public void setBlockPos(BlockPos blockPos) {
        this.blockPos = blockPos;
        cachedTint = -1;
        cachedMultiplier = -1;
        shx = shy = shz = 0;
    }

    public void reset() {
        this.world = null;
        this.state = null;
        this.blockPos = null;
        cachedTint = -1;
        cachedMultiplier = -1;
        shx = shy = shz = 0;
    }

    /** Forge 36's smooth-light matrix: computed by NeoForge's {@code SmoothQuadLighter} when it lights (see the class comment), nothing to do here. */
    public void updateLightMatrix() {
    }

    /** Forge 36: whether the block's collision shape is a full cube, and the packed light of the block and of its six neighbours. */
    public void updateFlatLighting() {
        if (world == null || blockPos == null) return;
        BlockState own = state != null ? state : world.getBlockState(blockPos);
        full = Block.isShapeFullBlock(own.getCollisionShape(world, blockPos));
        packed[0] = LevelRenderer.getLightColor(world, blockPos);
        for (Direction side : SIDES) packed[side.ordinal() + 1] = LevelRenderer.getLightColor(world, blockPos.relative(side));
    }

    public BlockAndTintGetter getWorld() {
        return world;
    }

    public BlockState getState() {
        return state;
    }

    public BlockPos getBlockPos() {
        return blockPos;
    }

    public float getShx() {
        return shx;
    }

    public float getShy() {
        return shy;
    }

    public float getShz() {
        return shz;
    }

    /** Forge 36's {@code getPackedLight()}: the packed light {@link #updateFlatLighting} read (the block's at 0, side {@code s} at {@code s.ordinal() + 1}). */
    public int[] getPackedLight() {
        return packed;
    }

    public boolean isFullCube() {
        return full;
    }

    public int getCachedTint() {
        return cachedTint;
    }

    public int getCachedMultiplier() {
        return cachedMultiplier;
    }
}
