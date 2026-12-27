package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 clock: its "time" model property follows the sun, with the hand swinging into place. */
public class ItemClock extends Item {
    public ItemClock() {
        addPropertyOverride(new ResourceLocation("time"), new IItemPropertyGetter() {
            private double rotation;
            private double rota;
            private long lastUpdateTick;

            @Override
            public float apply(ItemStack stack, World worldIn, EntityLivingBase entityIn) {
                legacyconnector.v1_12_2.net.minecraft.entity.Entity holder = entityIn != null ? entityIn : stack.getItemFrame();
                if (worldIn == null && holder != null) worldIn = Entity.mcc$get$world(holder);
                if (worldIn == null) return 0.0F;
                double time = World.mcc$get$provider(worldIn).isSurfaceWorld() ? (double) worldIn.getCelestialAngle(1.0F) : Math.random();
                return (float) wobble(worldIn, time);
            }

            private double wobble(World worldIn, double time) {
                if (worldIn.getTotalWorldTime() != lastUpdateTick) {
                    lastUpdateTick = worldIn.getTotalWorldTime();
                    double d = MathHelper.positiveModulo(time - rotation + 0.5D, 1.0D) - 0.5D;
                    rota += d * 0.1D;
                    rota *= 0.9D;
                    rotation = MathHelper.positiveModulo(rotation + rota, 1.0D);
                }
                return rotation;
            }
        });
    }
}
