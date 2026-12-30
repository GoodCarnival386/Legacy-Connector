package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.StringReader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** An animation state machine file names its first state {@code start_state} (Forge's AnimationStateMachine). */
class StateMachineStart1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theMachineStartsInTheStateTheFileNames() {
        var machine = ModelLoaderRegistry.mcc$readASM(new StringReader(
                "{\"parameters\":{},\"clips\":{},\"states\":[\"idle\",\"moving\"],\"transitions\":{\"idle\":\"moving\"},\"start_state\":\"idle\"}"));
        assertEquals("idle", machine.currentState());
        machine.transition("moving");
        assertEquals("moving", machine.currentState());
        assertThrows(IllegalStateException.class, () -> machine.transition("gone"));
    }
}
