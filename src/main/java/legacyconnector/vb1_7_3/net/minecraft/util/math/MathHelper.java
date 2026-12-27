package legacyconnector.vb1_7_3.net.minecraft.util.math;

/** Numeric helpers of raycasts, trajectories and world generation. Sine and cosine come from the game's table of 65536 steps, as in Beta: terrain depends on the last digits. */
public final class MathHelper {
    public static float sin(float v) { return net.minecraft.util.Mth.sin(v); }
    public static float cos(float v) { return net.minecraft.util.Mth.cos(v); }
    public static float sqrt(double v) { return (float) Math.sqrt(v); }
    public static float sqrt(float v) { return (float) Math.sqrt(v); }
    public static int floor(double v) { int i = (int) v; return v < i ? i - 1 : i; }
    public static int floor(float v) { int i = (int) v; return v < i ? i - 1 : i; }
    public static float abs(float v) { return v >= 0.0F ? v : -v; }
    /** The larger of the two amounts, without their signs. */
    public static double absMax(double a, double b) { return Math.max(a < 0.0 ? -a : a, b < 0.0 ? -b : b); }
    /** Rounded down, for a positive divisor. */
    public static int floorDiv(int v, int by) { return v < 0 ? -((-v - 1) / by) - 1 : v / by; }
    public static boolean isNullOrEmpty(String s) { return s == null || s.isEmpty(); }
}
