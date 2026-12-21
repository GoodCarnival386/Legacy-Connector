package org.kylepitcock.legacyconnector.v1_7_10.client;

/**
 * Which first-person arm event a handler has already run the legacy arm hooks for. Two handlers (the generic coremod places of the
 * first-person arm and a mod-specific one that predates them) call the same hooks of a mod's coremod, so a mod that draws its own
 * arm there drew it twice (a second arm in first person while a costume ability was used, #151). The handler that runs first claims
 * the event, the other leaves it alone. Render thread only.
 */
public final class ArmEventClaim {
    private static Object claimed;

    private ArmEventClaim() {}

    public static void claim(Object event) {
        claimed = event;
    }

    public static boolean isClaimed(Object event) {
        return event != null && claimed == event;
    }
}
