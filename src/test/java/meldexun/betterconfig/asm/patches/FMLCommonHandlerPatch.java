package meldexun.betterconfig.asm.patches;

/** Stand-in for the library's class of this name (BetterConfigs1122Test). */
public final class FMLCommonHandlerPatch {
    public static final class Hook {
        public static void initBetterConfig() {
            meldexun.betterconfig.ConfigManager.CALLS.add("init");
        }
    }
}
