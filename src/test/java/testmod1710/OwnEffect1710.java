package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect;

/** A "mod's" own class of effect: given again it keeps its time, and it ends itself with ten ticks left (Vampirism's illness). */
public class OwnEffect1710 extends PotionEffect {
    public int merged;
    public int performed;

    public OwnEffect1710(int potion, int duration) {
        super(potion, duration);
    }

    @Override
    public void combine(PotionEffect other) {
        merged++;
    }

    @Override
    public void performEffect(EntityLivingBase entity) {
        performed++;
    }

    @Override
    public boolean onUpdate(EntityLivingBase entity) {
        return getDuration() != 10 && super.onUpdate(entity);
    }
}
