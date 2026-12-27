package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.Comparator;
import net.minecraft.world.entity.Entity;

/** 1.13's {@code EntityAINearestAttackableTarget.Sorter}: nearest to the one who looks first. */
public class Sorter1132 implements Comparator<Entity> {
    private final Entity from;

    public Sorter1132(Entity from) {
        this.from = from;
    }

    @Override
    public int compare(Entity a, Entity b) {
        return Double.compare(from.distanceToSqr(a), from.distanceToSqr(b));
    }
}
