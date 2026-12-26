package legacyconnector.v1_7_10.org.lwjgl.opengl;

/**
 * LWJGL 2's {@code ContextAttribs} (not in LWJGL 3): the OpenGL version and profile a window is asked for. The game's window is there already, so the values
 * are only kept for whoever reads them. Each {@code with...} answers a changed copy.
 */
public final class ContextAttribs {
    public static final int CONTEXT_MAJOR_VERSION_ARB = 0x2091;
    public static final int CONTEXT_MINOR_VERSION_ARB = 0x2092;
    public static final int CONTEXT_PROFILE_MASK_ARB = 0x9126;
    public static final int CONTEXT_CORE_PROFILE_BIT_ARB = 1;
    public static final int CONTEXT_COMPATIBILITY_PROFILE_BIT_ARB = 2;
    public static final int CONTEXT_ES2_PROFILE_BIT_EXT = 4;
    public static final int CONTEXT_FLAGS_ARB = 0x2094;
    public static final int CONTEXT_DEBUG_BIT_ARB = 1;
    public static final int CONTEXT_FORWARD_COMPATIBLE_BIT_ARB = 2;
    public static final int CONTEXT_ROBUST_ACCESS_BIT_ARB = 4;
    public static final int CONTEXT_RESET_ISOLATION_BIT_ARB = 8;

    private final int majorVersion;
    private final int minorVersion;
    private final int profileMask;
    private final int contextFlags;

    public ContextAttribs() {
        this(1, 0);
    }

    public ContextAttribs(int majorVersion, int minorVersion) {
        this(majorVersion, minorVersion, 0, 0);
    }

    public ContextAttribs(int majorVersion, int minorVersion, int profileMask) {
        this(majorVersion, minorVersion, profileMask, 0);
    }

    public ContextAttribs(int majorVersion, int minorVersion, int profileMask, int contextFlags) {
        if (majorVersion < 0 || majorVersion > 4 || minorVersion < 0) throw new IllegalArgumentException("Invalid OpenGL version specified: " + majorVersion + '.' + minorVersion);
        this.majorVersion = majorVersion;
        this.minorVersion = minorVersion;
        this.profileMask = profileMask;
        this.contextFlags = contextFlags;
    }

    public int getMajorVersion() {
        return majorVersion;
    }

    public int getMinorVersion() {
        return minorVersion;
    }

    public int getProfileMask() {
        return profileMask;
    }

    public int getContextFlags() {
        return contextFlags;
    }

    public boolean isProfileCore() {
        return profileMask == CONTEXT_CORE_PROFILE_BIT_ARB;
    }

    public ContextAttribs withProfileCore(boolean on) {
        return new ContextAttribs(majorVersion, minorVersion, on ? CONTEXT_CORE_PROFILE_BIT_ARB : 0, contextFlags);
    }

    public boolean isProfileCompatibility() {
        return profileMask == CONTEXT_COMPATIBILITY_PROFILE_BIT_ARB;
    }

    public ContextAttribs withProfileCompatibility(boolean on) {
        return new ContextAttribs(majorVersion, minorVersion, on ? CONTEXT_COMPATIBILITY_PROFILE_BIT_ARB : 0, contextFlags);
    }

    public boolean isProfileES() {
        return profileMask == CONTEXT_ES2_PROFILE_BIT_EXT;
    }

    public ContextAttribs withProfileES(boolean on) {
        return new ContextAttribs(majorVersion, minorVersion, on ? CONTEXT_ES2_PROFILE_BIT_EXT : 0, contextFlags);
    }

    public boolean isDebug() {
        return (contextFlags & CONTEXT_DEBUG_BIT_ARB) != 0;
    }

    public ContextAttribs withDebug(boolean on) {
        return new ContextAttribs(majorVersion, minorVersion, profileMask, on ? contextFlags | CONTEXT_DEBUG_BIT_ARB : contextFlags & ~CONTEXT_DEBUG_BIT_ARB);
    }

    public boolean isForwardCompatible() {
        return (contextFlags & CONTEXT_FORWARD_COMPATIBLE_BIT_ARB) != 0;
    }

    public ContextAttribs withForwardCompatible(boolean on) {
        return new ContextAttribs(majorVersion, minorVersion, profileMask, on ? contextFlags | CONTEXT_FORWARD_COMPATIBLE_BIT_ARB : contextFlags & ~CONTEXT_FORWARD_COMPATIBLE_BIT_ARB);
    }

    public boolean isRobustAccess() {
        return (contextFlags & CONTEXT_ROBUST_ACCESS_BIT_ARB) != 0;
    }

    public ContextAttribs withRobustAccess(boolean on) {
        return new ContextAttribs(majorVersion, minorVersion, profileMask, on ? contextFlags | CONTEXT_ROBUST_ACCESS_BIT_ARB : contextFlags & ~CONTEXT_ROBUST_ACCESS_BIT_ARB);
    }

    public boolean isContextResetIsolation() {
        return (contextFlags & CONTEXT_RESET_ISOLATION_BIT_ARB) != 0;
    }

    public ContextAttribs withContextResetIsolation(boolean on) {
        return new ContextAttribs(majorVersion, minorVersion, profileMask, on ? contextFlags | CONTEXT_RESET_ISOLATION_BIT_ARB : contextFlags & ~CONTEXT_RESET_ISOLATION_BIT_ARB);
    }
}
