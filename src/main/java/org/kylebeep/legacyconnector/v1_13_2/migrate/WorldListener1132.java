package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 1.13's {@code IWorldEventListener}, dropped by 1.14: what a mod hands to {@code World.addEventListener}. {@link WorldListeners1132} tells it what the level
 * does. A method has the name its SRG id joins to (1.14's level renderer kept most of them), or the id where 1.14 has none; none is abstract, so that a
 * listener lacking one is never an error.
 */
public interface WorldListener1132 {
    /** {@code notifyBlockUpdate}. */
    default void blockChanged(BlockGetter level, BlockPos pos, BlockState oldState, BlockState newState, int flags) {}

    /** {@code notifyLightSet}: 1.14 moved the light to an engine of its own that reports sections, no blocks; never called. */
    default void func_174959_b(BlockPos pos) {}

    /** {@code markBlockRangeForRenderUpdate}. */
    default void setBlocksDirty(int x1, int y1, int z1, int x2, int y2, int z2) {}

    /** {@code playSoundToAllNearExcept}. */
    default void func_184375_a(Player player, SoundEvent sound, SoundSource category, double x, double y, double z, float volume, float pitch) {}

    /** {@code playRecord}: a jukebox plays by a level event since; never called. */
    default void playStreamingMusic(SoundEvent sound, BlockPos pos) {}

    default void addParticle(ParticleOptions particle, boolean ignoreRange, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {}

    default void addParticle(ParticleOptions particle, boolean ignoreRange, boolean minimise, double x, double y, double z, double xSpeed, double ySpeed,
            double zSpeed) {}

    /** {@code onEntityAdded}. */
    default void func_72703_a(Entity entity) {}

    /** {@code onEntityRemoved}. */
    default void func_72709_b(Entity entity) {}

    /** {@code broadcastSound}. */
    default void globalLevelEvent(int id, BlockPos pos, int data) {}

    /** {@code playEvent}. */
    default void levelEvent(Player player, int type, BlockPos pos, int data) {}

    /** {@code sendBlockBreakProgress}. */
    default void destroyBlockProgress(int breakerId, BlockPos pos, int progress) {}
}
