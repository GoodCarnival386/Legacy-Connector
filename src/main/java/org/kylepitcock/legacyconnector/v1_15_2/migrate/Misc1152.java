package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.phys.Vec3;

/** Small Minecraft 1.15.2 calls whose 1.21.1 form differs ({@code forward/1.15.2/mc-calls.tsv}): constructors that became factories, moved getters. */
public final class Misc1152 {
    private Misc1152() {}

    /** {@code new BlockPos(entity)}: the block the entity stands in. */
    public static BlockPos blockPos(Entity entity) {
        return entity.blockPosition();
    }

    /** {@code new Vec3(Vec3i)}: the corner of the block position (1.15 did not centre it). */
    public static Vec3 vec3(Vec3i v) {
        return Vec3.atLowerCornerOf(v);
    }

    /** {@code new BlockPos.MutableBlockPos(BlockPos)}. */
    public static BlockPos.MutableBlockPos mutable(BlockPos pos) {
        return pos.mutable();
    }

    /** {@code new BlockPos.MutableBlockPos(Entity)}. */
    public static BlockPos.MutableBlockPos mutable(Entity entity) {
        return entity.blockPosition().mutable();
    }

    /** {@code world.getSeed()} on any 1.15 world: the server level's or the generation region's seed, 0 on a client level (1.15 sent none either). */
    public static long seed(LevelReader level) {
        if (level instanceof WorldGenLevel g) return g.getSeed();
        return 0L;
    }

    /** {@code server.getLevelIdName()} (the world's folder / level name). */
    public static String levelIdName(MinecraftServer server) {
        return server.getWorldData().getLevelName();
    }

    /** An empty message for a 1.15 widget constructor that had none (sliders). */
    public static Component empty() {
        return Component.empty();
    }

    /** {@code blockEntity.load(tag)} called from outside the block entity: 1.21.1's public load (the registry access of its level). */
    public static void loadBlockEntity(net.minecraft.world.level.block.entity.BlockEntity be, net.minecraft.nbt.CompoundTag tag) {
        org.kylepitcock.legacyconnector.v1_16_5.migrate.BlockEntity1165.load(be, be.getBlockState(), tag);
    }

    /** {@code Block.Properties.lightValue(int)} (Mojang 1.15: lightLevel(int)): 1.16 takes the light per state. */
    public static net.minecraft.world.level.block.state.BlockBehaviour.Properties lightLevel(net.minecraft.world.level.block.state.BlockBehaviour.Properties properties, int light) {
        return properties.lightLevel(state -> light);
    }

    /**
     * Forge 1.15's {@code FMLServerStartingEvent.getCommandDispatcher()} (commands were registered there; 1.16 added RegisterCommandsEvent): the server's
     * dispatcher, which holds the commands NeoForge registered before this event, so the mod's commands join them.
     */
    public static com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> commandDispatcher(net.neoforged.neoforge.event.server.ServerStartingEvent event) {
        return event.getServer().getCommands().getDispatcher();
    }
}
