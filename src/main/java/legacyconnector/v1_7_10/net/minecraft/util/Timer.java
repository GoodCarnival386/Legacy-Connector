package legacyconnector.v1_7_10.net.minecraft.util;

/**
 * 1.7.10's game timer. The client's ({@code Minecraft.timer}, {@link #INSTANCE}) is told each frame what the game's timer says; how fast the client ticks
 * follows its {@link #timerSpeed} (slow motion, a frozen or a fast world), which the game's timer applies ({@code MinecraftTickLength1122Mixin}). A timer a
 * mod makes counts real time itself ({@link #updateTimer}).
 */
public class Timer {
    public static final Timer INSTANCE = new Timer(20.0F);

    float ticksPerSecond;
    private double lastHRTime;
    public int elapsedTicks;
    public float renderPartialTicks;
    public float timerSpeed = 1.0F;
    public float elapsedPartialTicks;
    private long lastSyncSysClock;
    private long lastSyncHRClock;
    private long field_74285_i;
    private double timeSyncAdjustment = 1.0D;

    public Timer(float ticksPerSecond) {
        this.ticksPerSecond = ticksPerSecond;
        this.lastSyncSysClock = System.currentTimeMillis();
        this.lastSyncHRClock = System.nanoTime() / 1000000L;
    }

    public void updateTimer() {
        if (this == INSTANCE) return; // the game's own timer runs the client; mcc$frame brings its answer
        mcc$advance(System.currentTimeMillis(), System.nanoTime() / 1000000L);
    }

    /** The body of {@link #updateTimer}, at the given milliseconds of the system's clock and of the high resolution one. */
    void mcc$advance(long system, long precise) {
        long passed = system - lastSyncSysClock;
        double now = precise / 1000.0D;
        if (passed <= 1000L && passed >= 0L) {
            field_74285_i += passed;
            if (field_74285_i > 1000L) {
                long passedPrecise = precise - lastSyncHRClock;
                double ratio = (double) field_74285_i / passedPrecise;
                timeSyncAdjustment += (ratio - timeSyncAdjustment) * 0.20000000298023224D;
                lastSyncHRClock = precise;
                field_74285_i = 0L;
            }
            if (field_74285_i < 0L) lastSyncHRClock = precise;
        } else {
            lastHRTime = now;
        }
        lastSyncSysClock = system;
        double seconds = (now - lastHRTime) * timeSyncAdjustment;
        lastHRTime = now;
        if (seconds < 0.0D) seconds = 0.0D;
        if (seconds > 1.0D) seconds = 1.0D;
        elapsedPartialTicks = (float) (elapsedPartialTicks + seconds * timerSpeed * ticksPerSecond);
        elapsedTicks = (int) elapsedPartialTicks;
        elapsedPartialTicks -= elapsedTicks;
        if (elapsedTicks > 10) elapsedTicks = 10;
        renderPartialTicks = elapsedPartialTicks;
    }

    /** Called by the layer with the partial tick of the frame being drawn. */
    public static void mcc$frame(float partialTick) {
        INSTANCE.renderPartialTicks = partialTick;
        INSTANCE.elapsedPartialTicks = partialTick;
    }

    /** The game's milliseconds of a client tick at the speed mods gave the client's timer; the value given while none changed it. */
    public static float mcc$clientTickLength(float millis) {
        return INSTANCE.mcc$tickLength(millis);
    }

    float mcc$tickLength(float millis) {
        float speed = timerSpeed * (ticksPerSecond / 20.0F);
        if (speed == 1.0F) return millis;
        return speed > 0.0F ? millis / speed : Float.POSITIVE_INFINITY; // at speed 0 the client stands still
    }
}
