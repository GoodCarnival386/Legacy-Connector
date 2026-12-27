package org.kylebeep.legacyconnector.compat.kubejs.old;

import dev.latvian.mods.kubejs.script.KubeJSContext;
import dev.latvian.mods.rhino.Callable;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.Function;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.ScriptableObject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Where the old scripts of one load run: {@link #files}, one scope all of them share (as the files of a script type did in KubeJS 6 and before), inside
 * {@link #api}, the names and calls KubeJS 2101 no longer has (old-scripts.js), inside KubeJS's own top scope, where the scripts written for 1.21.1 run.
 * Old files so see everything the others define; what they define themselves is put into the top scope where that name is still free.
 */
final class OldScope {
    private static final String KEY = "legacyconnector:old-scripts";
    static final String PRELUDE = "legacyconnector:old-scripts.js";

    final KubeJSContext cx;
    final Scriptable top;
    final ScriptableObject api;
    final ScriptableObject files;
    final OldHost host = new OldHost(this);
    final OldMembers members = new OldMembers();
    /** The old files by the name Rhino knows them under; true for one in the {@code onEvent} style of 1.18.2 and before. */
    final Map<String, Boolean> sources = new HashMap<>();
    private final Set<String> said = new HashSet<>();

    private OldScope(KubeJSContext cx, Scriptable top) {
        this.cx = cx;
        this.top = top;
        this.api = scope(cx, top);
        this.files = scope(cx, api);
    }

    private static ScriptableObject scope(Context cx, Scriptable parent) {
        ScriptableObject s = (ScriptableObject) cx.newObject(parent);
        s.setPrototype(null);
        s.setParentScope(parent);
        return s;
    }

    /** The context's old scope, or null when it ran no old script. */
    static OldScope of(Context cx) {
        return cx == null ? null : (OldScope) cx.getThreadLocal(KEY);
    }

    static OldScope create(KubeJSContext cx, Scriptable top) {
        OldScope scope = of(cx);
        if (scope != null) return scope;
        scope = new OldScope(cx, top);
        cx.putThreadLocal(KEY, scope);
        Function prelude = (Function) cx.evaluateString(top, prelude(), PRELUDE, 1, null);
        prelude.call(cx, top, top, new Object[] {scope.api, top, cx.javaToJS(scope.host, top)});
        return scope;
    }

    private static String prelude() {
        try (InputStream in = OldScope.class.getResourceAsStream("/legacyconnector/kubejs/old-scripts.js")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("old-scripts.js is missing from the Legacy Connector jar", e);
        }
    }

    Object run(String source, String name, int line) {
        sources.put(name, source.contains("onEvent") || source.contains("events.listen"));
        try {
            return cx.evaluateString(files, source, name, line, null);
        } finally {
            for (Object id : files.getIds(cx)) {
                if (id instanceof String s && !ScriptableObject.hasProperty(top, s, cx)) ScriptableObject.putProperty(top, s, files.get(cx, s, files), cx);
            }
        }
    }

    /** Where the running script is, as {@code file:line}, or null outside a script. */
    static String position(Context cx) {
        int[] line = new int[1];
        String source = Context.getSourcePositionFromStack(cx, line);
        return source == null ? null : source + ":" + line[0];
    }

    /** Whether the code calling right now is an old script's ({@code prelude}: or the layer's own old-scripts.js). */
    boolean calling(Context cx, boolean prelude) {
        String source = Context.getSourcePositionFromStack(cx, new int[1]);
        return source != null && (sources.containsKey(source) || prelude && source.equals(PRELUDE));
    }

    /** Whether the calling script is one of 1.18.2 and before, whose item values as ingredients compared their NBT. */
    boolean callingBefore119(Context cx) {
        return Boolean.TRUE.equals(sources.get(Context.getSourcePositionFromStack(cx, new int[1])));
    }

    /** Says something about the calling line once, in KubeJS's log and in the layer's report. */
    void say(String where, String what) {
        String line = where == null ? what : where + ": " + what;
        if (!said.add(line)) return;
        cx.getConsole().warn("Legacy Connector: " + line);
        OldScripts.report(line, what);
    }

    /** An error in an old handler: the first time in full, the same one again not at all. */
    void failed(Throwable t) {
        String where = null;
        if (t instanceof dev.latvian.mods.rhino.RhinoException r && r.sourceName() != null) where = r.sourceName() + ":" + r.lineNumber();
        if (where == null) where = position(cx);
        String line = (where == null ? "" : where + ": ") + t.getMessage();
        if (!said.add(line)) return;
        cx.getConsole().error("Error in an old script's handler (said once): " + line, t);
        OldScripts.report(line, String.valueOf(t.getMessage()));
    }

    Guard guard(Object handler) {
        return handler instanceof Guard g ? g : handler instanceof Callable c ? new Guard(this, c) : null;
    }
}
