package legacyconnector.vb1_7_3.net.minecraft.util.math;

/** Numeric helpers of raycasts, trajectories and world generation. Sine and cosine come from the game's table of 65536 steps, as in Beta: terrain depends on the last digits. */
public final class MathHelper {
    public static float sin(float v) { return net.minecraft.util.Mth.sin(v); }
    public static float cos(float v) { return net.minecraft.util.Mth.cos(v); }
    public static float sqrt(double v) { return (float) Math.sqrt(v); }
    public static float sqrt(float v) { return (float) Math.sqrt(v); }
    public static int floor(double v) { return (int) Math.floor(v); }
    public static int floor(float v) { return (int) Math.floor(v); }
    public static float abs(float v) { return Math.abs(v); }
}
