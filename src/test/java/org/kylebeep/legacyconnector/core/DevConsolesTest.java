package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** A failed console call shows its cause in its own message: a client scenario's answer is "error: " + that exception. */
class DevConsolesTest {
    @Test
    void failureMessageCarriesTheCause() {
        RuntimeException cause = new IllegalStateException("Accessing LegacyRandomSource from multiple threads");
        IllegalStateException e = DevConsoles.failed("DevScript.eval", cause);
        assertEquals("DevScript.eval failed: java.lang.IllegalStateException: Accessing LegacyRandomSource from multiple threads", e.getMessage());
        assertSame(cause, e.getCause());
    }

    @Test
    void failureWithoutCause() {
        assertEquals("DevScript.eval failed", DevConsoles.failed("DevScript.eval", null).getMessage());
    }

    /** The scenario runner shows the first line of an answer: "ScriptException:" and nothing after it told nobody what failed. */
    @Test
    void failureIsOneLineWithWhatItWraps() {
        var e = new javax.script.ScriptException(new RuntimeException("\nfirst\r\n  second", new IllegalStateException("root")));
        assertEquals("DevScript.eval failed: javax.script.ScriptException: java.lang.RuntimeException: | first | second; caused by java.lang.IllegalStateException: root",
                DevConsoles.failed("DevScript.eval", e).getMessage());
    }
}
