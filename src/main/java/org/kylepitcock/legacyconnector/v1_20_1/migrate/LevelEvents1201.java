package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * {@code LevelAccessor.levelEvent} of 1.20.1 mods: the events 1.21.1 dropped or gave another meaning. The switch of {@code LevelRenderer.levelEvent} was
 * compared case by case (Forge 36.2.39, 40.2.10, 43.2.11 and 47.4.0 against 21.1.268). Of 1.20.1's events 1003 and 2005 are gone, 1010 carries a jukebox
 * song's id instead of the disc's item id, and 1505 and {@code BoneMealItem.addGrowthParticles} show nothing any more for the data 0 or on a block that
 * is not bonemealable. Every other event is passed on as it is. The door events of 1.19.2 and older are {@code LevelEvents1192}'s: 1.20.1 had none.
 */
public final class LevelEvents1201 {
    private LevelEvents1201() {}

    /** Growth particles without a sound; 1.21.1 has no such event, so the layer's client shows it ({@code LevelRendererGrowthEventMixin}). */
    public static final int GROWTH = 2005;

    /** {@code levelEvent(type, pos, data)}. */
    public static void levelEvent(LevelAccessor level, int type, BlockPos pos, int data) {
        levelEvent(level, null, type, pos, data);
    }

    /** {@code levelEvent(player, type, pos, data)}: {@code player} has seen the event already. */
    public static void levelEvent(LevelAccessor level, Player player, int type, BlockPos pos, int data) {
        switch (type) {
            case 1003 -> sound(level, player, pos, SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 1.2F);
            case 1010 -> {
                int song = songId(level, data);
                if (song >= 0) level.levelEvent(player, 1010, pos, song); // 1.20.1 did nothing for an item that is no disc
            }
            case 1505 -> {
                level.levelEvent(player, GROWTH, pos, data);
                sound(level, player, pos, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 1.0F);
            }
            default -> level.levelEvent(player, type, pos, data);
        }
    }

    /**
     * What a level event did for a sound: every client but {@code player}'s plays it at the block's centre; a client level plays it itself, whoever
     * {@code player} is ({@code ClientLevel.playSound} would only do so for the client's own player).
     */
    public static void sound(LevelAccessor level, Player player, BlockPos pos, SoundEvent sound, SoundSource source, float pitch) {
        if (level instanceof Level l && l.isClientSide()) l.playLocalSound(pos, sound, source, 1.0F, pitch, false);
        else level.playSound(player, pos, sound, source, 1.0F, pitch);
    }

    /** Whether the item of this id is a disc: it has a song. */
    public static boolean isDisc(int itemId) {
        return song(itemId) != null;
    }

    private static JukeboxPlayable song(int itemId) {
        Item item = Item.byId(itemId);
        return item == null ? null : item.components().get(DataComponents.JUKEBOX_PLAYABLE);
    }

    /** The jukebox song registry id of the disc with this item id, or -1. */
    private static int songId(LevelAccessor level, int itemId) {
        JukeboxPlayable playable = song(itemId);
        if (playable == null) return -1;
        var songs = level.registryAccess().registryOrThrow(Registries.JUKEBOX_SONG);
        JukeboxSong song = songs.get(playable.song().key());
        return song == null ? -1 : songs.getId(song);
    }

    /**
     * {@code BoneMealItem.addGrowthParticles} as 1.16.5 to 1.20.1 had it (the same body in all four): the data 0 means 15, any block that is not air gets
     * them, over a solid block three times as many on top of it and in water three times as many around it. 1.21.1 asks the block for its bonemeal kind.
     */
    public static void addGrowthParticles(LevelAccessor level, BlockPos pos, int count) {
        if (count == 0) count = 15;
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        double spread = 0.5;
        double height;
        if (state.is(Blocks.WATER)) {
            count *= 3;
            height = 1.0;
            spread = 3.0;
        } else if (state.isSolidRender(level, pos)) {
            pos = pos.above();
            count *= 3;
            spread = 3.0;
            height = 1.0;
        } else {
            height = state.getShape(level, pos).max(Direction.Axis.Y);
        }
        level.addParticle(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0.0, 0.0, 0.0);
        RandomSource random = level.getRandom();
        for (int i = 0; i < count; i++) {
            double dx = random.nextGaussian() * 0.02;
            double dy = random.nextGaussian() * 0.02;
            double dz = random.nextGaussian() * 0.02;
            double edge = 0.5 - spread;
            double x = pos.getX() + edge + random.nextDouble() * spread * 2.0;
            double y = pos.getY() + random.nextDouble() * height;
            double z = pos.getZ() + edge + random.nextDouble() * spread * 2.0;
            if (!level.getBlockState(BlockPos.containing(x, y, z).below()).isAir()) level.addParticle(ParticleTypes.HAPPY_VILLAGER, x, y, z, dx, dy, dz);
        }
    }
}
