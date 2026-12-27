package legacyconnector.v1_12_2.net.minecraftforge.common;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecart;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;

/** Forge's global replacement for minecart collisions, set with {@code EntityMinecart.setCollisionHandler}. */
public interface IMinecartCollisionHandler {
    void onEntityCollision(EntityMinecart cart, Entity other);

    AxisAlignedBB getCollisionBox(EntityMinecart cart, Entity other);

    AxisAlignedBB getMinecartCollisionBox(EntityMinecart cart);

    AxisAlignedBB getBoundingBox(EntityMinecart cart);
}
