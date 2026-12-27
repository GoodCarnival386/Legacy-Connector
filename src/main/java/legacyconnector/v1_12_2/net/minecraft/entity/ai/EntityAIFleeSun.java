package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Burning under the open sky by day without a helmet: runs for the shade, also with a target. */
public class EntityAIFleeSun extends EntityAIBase {
    private final EntityCreature creature;
    private double shelterX;
    private double shelterY;
    private double shelterZ;
    private final double movementSpeed;

    public EntityAIFleeSun(EntityCreature creature, double speed) {
        this.creature = creature;
        this.movementSpeed = speed;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        World world = Entity.mcc$get$world(creature);
        if (world == null || !world.isDaytime() || !creature.isBurning()) return false;
        if (!world.canSeeSky(new BlockPos(creature.mcc$x(), creature.getEntityBoundingBox().minY, creature.mcc$z()))) return false;
        if (!creature.getItemStackFromSlot(EntityEquipmentSlot.HEAD).isEmpty()) return false;
        Vec3d shelter = findPossibleShelter(world);
        if (shelter == null) return false;
        shelterX = shelter.x;
        shelterY = shelter.y;
        shelterZ = shelter.z;
        return true;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return !creature.getNavigator().noPath();
    }

    @Override
    public void startExecuting() {
        creature.getNavigator().tryMoveToXYZ(shelterX, shelterY, shelterZ, movementSpeed);
    }

    private Vec3d findPossibleShelter(World world) {
        Random random = creature.getRNG();
        BlockPos feet = new BlockPos(creature.mcc$x(), creature.getEntityBoundingBox().minY, creature.mcc$z());
        for (int i = 0; i < 10; ++i) {
            BlockPos to = feet.add(random.nextInt(20) - 10, random.nextInt(6) - 3, random.nextInt(20) - 10);
            if (!world.canSeeSky(to) && creature.getBlockPathWeight(to) < 0.0F) return new Vec3d(to.getX(), to.getY(), to.getZ());
        }
        return null;
    }
}
