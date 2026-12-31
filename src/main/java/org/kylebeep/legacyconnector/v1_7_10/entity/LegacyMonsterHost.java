package org.kylebeep.legacyconnector.v1_7_10.entity;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

/**
 * Host of a legacy hostile mob ({@code IMob}): an {@link Enemy}. Only the mob itself leaves a peaceful world
 * ({@code EntityMob}, slimes and ghasts did, a mod's other {@code IMob}s stayed), so the game's rule for monsters is not used.
 */
public class LegacyMonsterHost extends LegacyMobHost implements Enemy {
    public LegacyMonsterHost(EntityType<? extends LegacyMonsterHost> type, Level level, Entity adopted) {
        super(type, level, adopted);
    }
}
