package org.kylebeep.legacyconnector.compat.kubejs.old;

import dev.latvian.mods.kubejs.event.EventExit;
import dev.latvian.mods.rhino.BaseFunction;
import dev.latvian.mods.rhino.Callable;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.WrappedException;

/**
 * A handler of an old script. An error in it is logged once with file and line (an event that fires every tick would fill the log), and the other handlers
 * go on; the exit of {@code event.cancel()} passes through.
 */
final class Guard extends BaseFunction {
    private final Callable target;
    private final OldScope scope;

    Guard(OldScope scope, Callable target) {
        super(scope.api, null);
        this.scope = scope;
        this.target = target;
    }

    @Override
    public Object call(Context cx, Scriptable callScope, Scriptable thisObj, Object[] args) {
        try {
            return target.call(cx, callScope, thisObj, args);
        } catch (Throwable t) {
            Throwable cause = t;
            while (cause instanceof WrappedException w && w.getWrappedException() != null) cause = w.getWrappedException();
            if (cause instanceof EventExit || cause instanceof VirtualMachineError) throw t;
            scope.failed(cause);
            return null;
        }
    }

    @Override
    public String getFunctionName() {
        return target instanceof BaseFunction f ? f.getFunctionName() : "";
    }
}
