package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityArrow;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntitySpectralArrow;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 spectral arrow: bows shoot the glowing one. */
public class ItemSpectralArrow extends ItemArrow {
    @Override
    public EntityArrow createArrow(World worldIn, ItemStack stack, EntityLivingBase shooter) {
        return new EntitySpectralArrow(worldIn, shooter);
    }
}
