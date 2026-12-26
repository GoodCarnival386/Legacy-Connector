package org.kylebeep.legacyconnector.compat.kubejs.old;

import dev.latvian.mods.rhino.BaseFunction;
import dev.latvian.mods.rhino.Callable;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.Undefined;

/**
 * An object whose members a JavaScript function answers ({@code name => value}, undefined for "none"), as a Proxy would: Rhino has none. With a
 * {@code call} function it can be called too. Members a script sets are kept.
 */
final class Answers extends BaseFunction {
    private final Callable get;
    private final Callable call;

    Answers(Scriptable scope, Callable get, Callable call) {
        super(scope, null);
        this.get = get;
        this.call = call;
    }

    @Override
    public Object get(Context cx, String name, Scriptable start) {
        Object own = super.get(cx, name, start);
        if (own != NOT_FOUND && !name.equals("name") && !name.equals("length")) return own;
        Object v = get == null ? null : get.call(cx, getParentScope(), start, new Object[] {name});
        return v == null || v == NOT_FOUND || Undefined.isUndefined(v) ? NOT_FOUND : v;
    }

    @Override
    public boolean has(Context cx, String name, Scriptable start) {
        return get(cx, name, start) != NOT_FOUND;
    }

    @Override
    public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
        return call == null ? Undefined.INSTANCE : call.call(cx, scope, thisObj, args);
    }
}
