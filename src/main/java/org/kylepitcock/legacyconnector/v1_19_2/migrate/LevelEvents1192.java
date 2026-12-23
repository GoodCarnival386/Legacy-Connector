package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LevelEvents1201;

/**
 * {@code LevelAccessor.levelEvent} of mods of 1.19.2 and older: doors, trapdoors and gates sounded through level events, which 1.20.1 no longer had (1011,
 * the iron door closing, stops a jukebox song there), and a record was stopped by event 1010 with an item that is no disc. Read in
 * {@code LevelRenderer.levelEvent} of Forge 36.2.39, 40.2.10 and 43.2.11: volume 1, pitch 0.9 to 1. The rest is 1.20.1's.
 */
public final class LevelEvents1192 {
    private LevelEvents1192() {}

    public static void levelEvent(LevelAccessor level, int type, BlockPos pos, int data) {
        levelEvent(level, null, type, pos, data);
    }

    public static void levelEvent(LevelAccessor level, Player player, int type, BlockPos pos, int data) {
        SoundEvent door = doorSound(type);
        if (door != null) LevelEvents1201.sound(level, player, pos, door, SoundSource.BLOCKS, level.getRandom().nextFloat() * 0.1F + 0.9F);
        else if (type == 1010 && !LevelEvents1201.isDisc(data)) level.levelEvent(player, 1011, pos, 0);
        else LevelEvents1201.levelEvent(level, player, type, pos, data);
    }

    static SoundEvent doorSound(int type) {
        return switch (type) {
            case 1005 -> SoundEvents.IRON_DOOR_OPEN;
            case 1006 -> SoundEvents.WOODEN_DOOR_OPEN;
            case 1007 -> SoundEvents.WOODEN_TRAPDOOR_OPEN;
            case 1008 -> SoundEvents.FENCE_GATE_OPEN;
            case 1011 -> SoundEvents.IRON_DOOR_CLOSE;
            case 1012 -> SoundEvents.WOODEN_DOOR_CLOSE;
            case 1013 -> SoundEvents.WOODEN_TRAPDOOR_CLOSE;
            case 1014 -> SoundEvents.FENCE_GATE_CLOSE;
            case 1036 -> SoundEvents.IRON_TRAPDOOR_CLOSE;
            case 1037 -> SoundEvents.IRON_TRAPDOOR_OPEN;
            default -> null;
        };
    }
}
