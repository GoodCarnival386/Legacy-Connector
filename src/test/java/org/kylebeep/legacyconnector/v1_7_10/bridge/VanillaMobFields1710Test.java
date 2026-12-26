package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.boss.EntityDragon;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySlime;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** Fields of the game's own mobs that stayed at their first value for a 1.7.10 mod. */
class VanillaMobFields1710Test {
    @BeforeAll
    static void game() {
        GameForTests.living();
    }

    private static <T extends net.minecraft.world.entity.Entity> T made(EntityType<T> type) throws ReflectiveOperationException {
        return type.create(BlocksLevel.of(Map.of()).withWorldData());
    }

    @Test
    void aSlimesSquashAndTheDragonsDeathAreTheGames() throws ReflectiveOperationException {
        var slime = made(EntityType.SLIME);
        slime.squish = 0.75F;
        assertEquals(0.75F, EntitySlime.mcc$get$squishFactor((EntitySlime) VanillaMobViews.create(slime)));
        var dragon = made(EntityType.ENDER_DRAGON);
        dragon.dragonDeathTime = 150;
        var old = (EntityDragon) VanillaMobViews.create(dragon);
        assertEquals(150, EntityDragon.mcc$get$deathTicks(old));
        EntityDragon.mcc$set$deathTicks(old, 199);
        assertEquals(199, dragon.dragonDeathTime);
    }
}
