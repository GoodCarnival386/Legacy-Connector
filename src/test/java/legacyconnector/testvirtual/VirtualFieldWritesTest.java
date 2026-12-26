package legacyconnector.testvirtual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import org.kylebeep.legacyconnector.compat.jdk.ReflectionCompat;
import org.junit.jupiter.api.Test;

/**
 * Reflective writes of a field the shim only mimics reach its {@code mcc$set$} accessor for every primitive setter, as {@code Field.set} did
 * already, and so does 1.12.2's {@code ReflectionHelper.setPrivateValue}. (The package starts with {@code legacyconnector.} like the shim's.)
 */
class VirtualFieldWritesTest {
    public static final class Mimic {
        @Deprecated
        public int count;
        @Deprecated
        public boolean flag;
        @Deprecated
        public long big;
        @Deprecated
        public float ratio;
        @Deprecated
        public double precise;

        int storedCount;
        boolean storedFlag;
        long storedBig;
        float storedRatio;
        double storedPrecise;

        public static int mcc$get$count(Mimic m) { return m.storedCount; }
        public static void mcc$set$count(Mimic m, int v) { m.storedCount = v; }
        public static boolean mcc$get$flag(Mimic m) { return m.storedFlag; }
        public static void mcc$set$flag(Mimic m, boolean v) { m.storedFlag = v; }
        public static long mcc$get$big(Mimic m) { return m.storedBig; }
        public static void mcc$set$big(Mimic m, long v) { m.storedBig = v; }
        public static float mcc$get$ratio(Mimic m) { return m.storedRatio; }
        public static void mcc$set$ratio(Mimic m, float v) { m.storedRatio = v; }
        public static double mcc$get$precise(Mimic m) { return m.storedPrecise; }
        public static void mcc$set$precise(Mimic m, double v) { m.storedPrecise = v; }
    }

    private static Field field(String name) throws NoSuchFieldException {
        return Mimic.class.getField(name);
    }

    @Test
    void primitiveSettersGoToTheAccessors() throws Exception {
        Mimic m = new Mimic();
        ReflectionCompat.setInt(field("count"), m, 7);
        ReflectionCompat.setBoolean(field("flag"), m, true);
        ReflectionCompat.setLong(field("big"), m, 1L << 40);
        ReflectionCompat.setFloat(field("ratio"), m, 0.5F);
        ReflectionCompat.setDouble(field("precise"), m, 2.25D);
        assertEquals(7, m.storedCount);
        assertTrue(m.storedFlag);
        assertEquals(1L << 40, m.storedBig);
        assertEquals(0.5F, m.storedRatio);
        assertEquals(2.25D, m.storedPrecise);
        assertEquals(7, ReflectionCompat.getInt(field("count"), m));
    }

    @Test
    void reflectionHelperWritesGoToTheAccessors() {
        Mimic m = new Mimic();
        legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.ReflectionHelper.setPrivateValue(Mimic.class, m, 12, "count");
        assertEquals(12, m.storedCount);
        assertEquals(12, (int) legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.ReflectionHelper.getPrivateValue(Mimic.class, m, "count"));
    }

    /** What a mod reads every tick: an instance and a static mimic, and a plain field, whose instance getter of the same name must not be taken. */
    public static final class Watched {
        @Deprecated
        public int seen;
        @Deprecated
        public static int total;
        public int plain = 3;
        int storedSeen;
        static int storedTotal;

        public static int mcc$get$seen(Watched w) { return w.storedSeen; }
        public static int mcc$get$total() { return storedTotal; }
        public int mcc$get$plain() { return -1; }
    }

    @Test
    void repeatedReadsStayLive1710() {
        Watched w = new Watched();
        for (int i = 1; i <= 3; i++) {
            w.storedSeen = i;
            Watched.storedTotal = 10 * i;
            w.plain = 100 * i;
            assertEquals(i, (int) legacyconnector.v1_7_10.cpw.mods.fml.relauncher.ReflectionHelper.getPrivateValue(Watched.class, w, "seen"));
            assertEquals(10 * i, (int) legacyconnector.v1_7_10.cpw.mods.fml.relauncher.ReflectionHelper.getPrivateValue(Watched.class, null, "total"));
            assertEquals(100 * i, (int) legacyconnector.v1_7_10.cpw.mods.fml.relauncher.ReflectionHelper.getPrivateValue(Watched.class, w, "plain"));
        }
    }

    @Test
    void repeatedReadsStayLive1122() {
        Watched w = new Watched();
        for (int i = 1; i <= 3; i++) {
            w.storedSeen = i;
            w.plain = 100 * i;
            assertEquals(i, (int) legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.ReflectionHelper.getPrivateValue(Watched.class, w, "seen"));
            assertEquals(100 * i, (int) legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.ReflectionHelper.getPrivateValue(Watched.class, w, "plain"));
        }
    }
}
