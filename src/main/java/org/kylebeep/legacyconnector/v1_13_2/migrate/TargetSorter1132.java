package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.Comparator;
import net.minecraft.world.entity.Entity;

/** 1.13's {@code EntityAINearestAttackableTarget.Sorter}: the entity nearer to the one that looks comes first. */
public class TargetSorter1132 implements Comparator<Entity> {
    private final Entity entity;

    public TargetSorter1132(Entity entity) {
        this.entity = entity;
    }

    @Override
    public int compare(Entity a, Entity b) {
        return Double.compare(entity.distanceToSqr(a), entity.distanceToSqr(b));
    }
}
