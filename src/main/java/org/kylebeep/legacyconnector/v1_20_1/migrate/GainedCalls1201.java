package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

/** The {@code Operation} an old {@code @WrapOperation} handler gets for a call that has more parameters in 1.21.1 (loader {@code CallShape1201}). */
public final class GainedCalls1201 {
    private GainedCalls1201() {}

    /**
     * @param given the operands the game makes the call with
     * @param places per old operand, its place among them (comma separated); the handler may pass other values, the added ones stay the game's
     */
    public static <R> Operation<R> operation(Operation<R> original, Object[] given, String places) {
        return old -> {
            String[] at = places.isEmpty() ? new String[0] : places.split(",");
            if (old.length != at.length) throw new IllegalArgumentException("Legacy Connector: the wrapped call takes " + at.length + " values, the mod passed " + old.length);
            Object[] now = given.clone();
            for (int i = 0; i < at.length; i++) now[Integer.parseInt(at[i])] = old[i];
            return original.call(now);
        };
    }
}
