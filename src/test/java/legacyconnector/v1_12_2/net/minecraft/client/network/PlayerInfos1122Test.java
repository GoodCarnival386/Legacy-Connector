package legacyconnector.v1_12_2.net.minecraft.client.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The client's map of players is one map: a mod's entry stays in it, players come and go by themselves. */
class PlayerInfos1122Test {
    private record Player(UUID id, String name) {}

    @Test
    void whatAModPutsInStays() {
        var players = new NetHandlerPlayClient.PlayerInfos<Player, String>();
        Player a = new Player(new UUID(0, 1), "a"), b = new Player(new UUID(0, 2), "b");
        Object server = new Object();
        players.follow(server, List.of(a, b), Player::id, Player::name);
        assertEquals("a", players.map.get(a.id()));
        players.map.put(a.id(), "mod's a");
        UUID own = new UUID(0, 9);
        players.map.put(own, "mod's own");
        players.follow(server, List.of(a, b), Player::id, Player::name);
        assertEquals("mod's a", players.map.get(a.id()), "the next read had made it anew");
        players.follow(server, List.of(b), Player::id, Player::name);
        assertFalse(players.map.containsKey(a.id()), "left");
        assertTrue(players.map.containsKey(own));
        Player again = new Player(b.id(), "b again");
        players.follow(server, List.of(again), Player::id, Player::name);
        assertEquals("b again", players.map.get(b.id()), "left and came back between two reads");
        players.follow(new Object(), List.of(a), Player::id, Player::name);
        assertEquals(java.util.Set.of(a.id()), players.map.keySet(), "another server");
    }
}
