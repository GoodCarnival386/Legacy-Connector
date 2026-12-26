package org.kylebeep.legacyconnector.core.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The 1.21.1 add packet for an entity a legacy mod spawns through Forge's {@code NetworkHooks.getEntitySpawningPacket}. Forge's message had no data number
 * and the client entity kept what its constructor set; 1.21.1 reads the number (and for hanging entities the block) back into the vanilla part of the
 * entity, and 0 there can destroy it: air for a falling block (which then removes itself), no owner for a fishing hook (which is killed).
 */
public final class ForgeSpawnData {
    private ForgeSpawnData() {}

    public static ClientboundAddEntityPacket packet(Entity entity, ServerEntity tracker) {
        BlockPos attached = attachedAt(entity);
        return attached == null ? new ClientboundAddEntityPacket(entity, tracker, data(entity)) : new ClientboundAddEntityPacket(entity, data(entity), attached);
    }

    /** The block of a hanging entity or leash knot, which 1.21.1 sends in place of the entity's position; null for any other entity. */
    static BlockPos attachedAt(Entity entity) {
        return entity instanceof BlockAttachedEntity attached ? attached.getPos() : null;
    }

    static int data(Entity entity) {
        // sand, the block of a newly constructed falling block: what Forge's client entity held. A mod that shows another block sends it itself
        if (entity instanceof FallingBlockEntity) return Block.getId(Blocks.SAND.defaultBlockState());
        if (entity instanceof Projectile projectile) {
            Entity owner = projectile.getOwner();
            return owner == null ? 0 : owner.getId();
        }
        if (entity instanceof HangingEntity hanging) return hanging.getDirection().get3DDataValue();
        if (entity instanceof Warden warden) return warden.hasPose(Pose.EMERGING) ? 1 : 0;
        return 0;
    }
}
