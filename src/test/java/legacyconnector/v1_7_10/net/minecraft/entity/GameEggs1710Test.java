package legacyconnector.v1_7_10.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The game's own eggs are in the table, in its order (colours read from 1.7.10's EntityList). */
class GameEggs1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theTableStartsWithTheGamesEggs() {
        var creeper = assertInstanceOf(EntityList.EntityEggInfo.class, EntityList.entityEggs.get(50));
        assertEquals(894731, creeper.primaryColor);
        assertEquals(0, creeper.secondaryColor);
        assertFalse(EntityList.entityEggs.containsKey(63), "the dragon had none");
        assertEquals(List.of(50, 51, 52, 54), List.copyOf(EntityList.entityEggs.keySet()).subList(0, 4));
    }
}
