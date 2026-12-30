package org.kylebeep.legacyconnector.core;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The crumbs of an item that breaks at its owner, as {@code EntityLivingBase.renderBrokenItemStack} drew them up to 1.12.2: only a client shows them. */
public final class BrokenItems {
    private BrokenItems() {}

    public static void crumbs(LivingEntity owner, ItemStack stack) {
        var level = owner.level();
        if (level == null || !level.isClientSide || stack.isEmpty()) return;
        var random = owner.getRandom();
        for (int i = 0; i < 5; i++) {
            Vec3 speed = turned(owner, new Vec3((random.nextFloat() - 0.5D) * 0.1D, Math.random() * 0.1D + 0.1D, 0.0D));
            double down = -random.nextFloat() * 0.6D - 0.3D;
            Vec3 at = turned(owner, new Vec3((random.nextFloat() - 0.5D) * 0.3D, down, 0.6D)).add(owner.getX(), owner.getEyeY(), owner.getZ());
            level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)), at.x, at.y, at.z, speed.x, speed.y + 0.05D, speed.z);
        }
    }

    private static Vec3 turned(LivingEntity owner, Vec3 v) {
        float turn = (float) (Math.PI / 180.0D);
        return v.xRot(-owner.getXRot() * turn).yRot(-owner.getYRot() * turn);
    }
}
