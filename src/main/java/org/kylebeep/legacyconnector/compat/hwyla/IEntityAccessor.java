package org.kylebeep.legacyconnector.compat.hwyla;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Waila's view of the entity the crosshair is on. */
public interface IEntityAccessor {
    Level getWorld();

    Player getPlayer();

    Entity getEntity();

    HitResult getHitResult();

    Vec3 getRenderingPosition();

    CompoundTag getServerData();

    double getPartialFrame();
}
