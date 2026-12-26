package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityTameable;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Follows the owner (flying pets, which also land on leaves). */
public class EntityAIFollowOwnerFlying extends EntityAIFollowOwner {
    private final EntityTameable mcc$pet;

    public EntityAIFollowOwnerFlying(EntityTameable tameable, double followSpeed, float minDist, float maxDist) {
        super(tameable, followSpeed, minDist, maxDist);
        this.mcc$pet = tameable;
    }

    @Override
    protected boolean isTeleportFriendlyBlock(int x, int z, int y, int xOffset, int zOffset) {
        World world = Entity.mcc$get$world(mcc$pet);
        BlockPos feet = new BlockPos(x + xOffset, y, z + zOffset);
        IBlockState ground = world.getBlockState(feet.down());
        return (ground.isTopSolid() || ground.getMaterial() == Material.LEAVES) && world.isAirBlock(feet) && world.isAirBlock(feet.up());
    }
}
