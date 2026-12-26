package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.potion.Potion;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect;

/** A "mod's" own class of effect: given again it keeps its time, and it ends itself with ten ticks left (Vampirism's illness). */
public class OwnEffect1122 extends PotionEffect {
    public int merged;
    public int performed;

    public OwnEffect1122(Potion potion, int duration) {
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
