package com.mrcrayfish.framework.api.network;

/** The shape of Framework 0.13's record; only the tests see it. */
public record FrameworkResponse(boolean state, String message) {
    public static FrameworkResponse success() {
        return new FrameworkResponse(true, "");
    }

    public static FrameworkResponse error(String message) {
        return new FrameworkResponse(false, message);
    }
}
