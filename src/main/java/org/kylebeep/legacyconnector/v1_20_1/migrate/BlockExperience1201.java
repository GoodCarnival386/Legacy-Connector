package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.BreakExperience;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * When Forge (to 1.20.1) asked a block for its experience. A player's break: {@code getExpDrop} with the break event, while the block and its block entity were
 * still there, and {@code spawnAfterBreak} with {@code false} at the end. Every other break (an explosion's neighbour, a piston, water, a machine):
 * {@code spawnAfterBreak} with {@code true}, where the game's ores gave theirs, and no {@code getExpDrop}. NeoForge asks {@code getExpDrop} for the drops of
 * both, when the block is gone, and passes {@code false} to both. Only for blocks of translated mods that override one of the two.
 */
public final class BlockExperience1201 {
    private BlockExperience1201() {}

    private static final ClassValue<Boolean> OWN_EXPERIENCE = own("getExpDrop", int.class, BlockState.class, LevelAccessor.class, BlockPos.class,
            BlockEntity.class, Entity.class, ItemStack.class);
    private static final ClassValue<Boolean> OWN_AFTER_BREAK = own("spawnAfterBreak", void.class, BlockState.class, ServerLevel.class, BlockPos.class,
            ItemStack.class, boolean.class);

    private static ClassValue<Boolean> own(String name, Class<?> returns, Class<?>... params) {
        return new ClassValue<>() {
            @Override
            protected Boolean computeValue(Class<?> type) {
                OwnMethods1201.Own own = OwnMethods1201.nearest(type, OwnMethods1201::belowTheGame, name, returns, params);
                return own != null && LegacyCallers.fromTranslatedJar(own.owner());
            }
        };
    }

    private record Asked(Level level, BlockPos pos, Block block, int experience) {}

    /** The block a player is breaking right now. */
    private static final ThreadLocal<Asked> ASKED = new ThreadLocal<>();

    /** A player's break of the block at {@code pos}: a block with an answer of its own is asked first. */
    public static boolean breaking(ServerLevel level, BlockPos pos, Player player, BooleanSupplier destroy) {
        BlockState state = level.getBlockState(pos);
        if (!OWN_EXPERIENCE.get(state.getBlock().getClass()) || player.isCreative()) return destroy.getAsBoolean();
        return asked(level, pos, state.getBlock(), BreakExperience.of(player, level, pos, state), destroy);
    }

    static boolean asked(Level level, BlockPos pos, Block block, int experience, BooleanSupplier destroy) {
        Asked before = ASKED.get(); // a break event's listener may break further blocks
        ASKED.set(new Asked(level, pos.immutable(), block, experience));
        try {
            return destroy.getAsBoolean();
        } finally {
            if (before == null) ASKED.remove();
            else ASKED.set(before);
        }
    }

    /** What the block answered before its break began, or null when none is going on there. */
    public static Integer asked(LevelAccessor level, BlockPos pos, Block block) {
        Asked asked = ASKED.get();
        return asked != null && asked.level == level && asked.block == block && asked.pos.equals(pos) ? asked.experience : null;
    }

    /** The experience among a block's drops, in place of NeoForge's question. */
    public static int ofDrops(BlockState state, LevelAccessor level, BlockPos pos, BlockEntity blockEntity, Entity breaker, ItemStack tool, IntSupplier original) {
        Class<?> block = state.getBlock().getClass();
        if (!OWN_EXPERIENCE.get(block)) return original.getAsInt();
        return ofDrops(breaker instanceof Player, asked(level, pos, state.getBlock()), original,
                () -> GapCompat.gameExpDrop(state.getBlock(), state, level, pos, blockEntity, breaker, tool));
    }

    /** {@code game}: what the game class above the mod's gave in {@code spawnAfterBreak}. */
    static int ofDrops(boolean player, Integer asked, IntSupplier original, IntSupplier game) {
        if (!player) return game.getAsInt();
        return asked != null ? asked : original.getAsInt();
    }

    private static final class AfterBreak {
        boolean games;
    }

    private static final ThreadLocal<AfterBreak> AFTER_BREAK = new ThreadLocal<>();

    /** Whether {@code spawnAfterBreak} is a translated mod's that Forge told to give the experience. */
    public static boolean gives(BlockState state, Entity breaker) {
        return !(breaker instanceof Player) && OWN_AFTER_BREAK.get(state.getBlock().getClass());
    }

    /** Runs such a {@code spawnAfterBreak}: true when it handed on to the game's, whose experience is the one among the drops. */
    public static boolean giving(Runnable spawnAfterBreak) {
        AfterBreak before = AFTER_BREAK.get();
        AfterBreak now = new AfterBreak();
        AFTER_BREAK.set(now);
        try {
            spawnAfterBreak.run();
        } finally {
            if (before == null) AFTER_BREAK.remove();
            else AFTER_BREAK.set(before);
        }
        return now.games;
    }

    /** The flag of {@code super.spawnAfterBreak(state, level, pos, tool, dropExperience)} in a translated block: the game's own gives none any more. */
    public static boolean above(boolean dropExperience) {
        AfterBreak now = AFTER_BREAK.get();
        if (now != null && dropExperience) now.games = true;
        return dropExperience;
    }
}
