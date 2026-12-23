package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;

/** A mod's entity whose overrides call {@code super}. In a package of its own: the layer's classes are no mod's, their overrides are not asked. */
public class CallingEntity extends Entity {
    public int velocities, collisions;

    public CallingEntity(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    @Override
    public void setVelocity(double x, double y, double z) {
        velocities++;
        super.setVelocity(x, y, z);
    }

    @Override
    public void applyEntityCollision(Entity other) {
        collisions++;
        super.applyEntityCollision(other);
    }

    @Override
    public Entity getControllingPassenger() {
        return super.getControllingPassenger();
    }
}
