package org.kylebeep.legacyconnector.core.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.scores.Scoreboard;
import org.junit.jupiter.api.Test;

/** Only a hosted mob that names a team it is not in may leave that team without the game's complaint (#184). */
class NamedTeamsTest {
    @Test
    void aMobMayLeaveOnlyTheTeamItNames() {
        var board = new Scoreboard();
        var blue = board.addPlayerTeam("BLU");
        var red = board.addPlayerTeam("RED");
        var mob = new NamedTeams.Named();
        assertFalse(NamedTeams.onlyNamed(board, "mob", blue), "nobody named it yet");
        assertSame(blue, NamedTeams.answered("mob", true, mob, blue));
        assertTrue(NamedTeams.onlyNamed(board, "mob", blue));
        assertFalse(NamedTeams.onlyNamed(board, "mob", red));
        assertFalse(NamedTeams.onlyNamed(board, "wolf", blue), "any other name keeps the game's rule");
        board.addPlayerToTeam("mob", blue);
        assertFalse(NamedTeams.onlyNamed(board, "mob", blue), "a real member is taken off the list");
        board.removePlayerFromTeam("mob", blue);
        NamedTeams.answered("mob", true, mob, red);
        assertFalse(NamedTeams.onlyNamed(board, "mob", blue));
        assertTrue(NamedTeams.onlyNamed(board, "mob", red));
    }

    /** One mob in a single player game: the server's team is another object than the client's. */
    @Test
    void theTwoSidesAreKeptApart() {
        var client = new Scoreboard();
        var server = new Scoreboard();
        var here = client.addPlayerTeam("BLU");
        var there = server.addPlayerTeam("BLU");
        var shown = new NamedTeams.Named();
        var real = new NamedTeams.Named();
        NamedTeams.answered("same", true, shown, here);
        NamedTeams.answered("same", false, real, there);
        assertTrue(NamedTeams.onlyNamed(client, "same", here));
        assertTrue(NamedTeams.onlyNamed(server, "same", there));
        NamedTeams.answered("same", true, shown, null);
        assertFalse(NamedTeams.onlyNamed(client, "same", here));
    }
}
