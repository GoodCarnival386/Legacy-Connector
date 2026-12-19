package org.kylepitcock.legacyconnector.compat.kubejs.zen;

import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;

/**
 * Parses JavaScript with the Rhino fork KubeJS 7 uses (rhino-neoforge 2006.2.4), standalone: {@link Context#compileString}
 * parses and compiles without running anything, so a syntax Rhino rejects fails here exactly as it would in game.
 */
final class RhinoCheck {
    private static final ContextFactory FACTORY = new ContextFactory();

    private RhinoCheck() {
    }

    /** Returns null when the script compiles, else Rhino's message. */
    static String syntaxError(String js, String name) {
        Context cx = FACTORY.enter();
        try {
            cx.compileString(js, name, 1, null);
            return null;
        } catch (RuntimeException e) {
            return e.getMessage();
        }
    }

    static Context enter() {
        return FACTORY.enter();
    }
}
