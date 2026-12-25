package testmod1122;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's mob that writes down the dice its AI tasks throw; every number falls to the lowest one. */
public class Tasked1122 extends EntityZombie {
    public final List<Integer> dice = new ArrayList<>();
    public EntityLivingBase target;
    private Random random;

    public Tasked1122(World world) {
        super(world);
    }

    @Override
    public Random getRNG() {
        if (dice == null) return super.getRNG(); // the parent's constructor asks already
        if (random == null) {
            random = new Random() {
                @Override
                public int nextInt(int bound) {
                    dice.add(bound);
                    return 0;
                }
            };
        }
        return random;
    }

    @Override
    public EntityLivingBase getAttackTarget() {
        return target;
    }
}
