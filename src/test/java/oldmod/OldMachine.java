package oldmod;

import java.util.ArrayList;
import java.util.List;

/** A block class of an old mod, with what its generators use while they set such blocks down. */
public class OldMachine {
    /** On while a generator places the parts, so that none of them looks for the others (HBM's {@code BlockDummyable.safeRem}). */
    public static boolean placing;
    public static Object target;
    public static int rotation = 2;
    /** Set to one value only: a note that stays, not a switch. */
    public static boolean everBuilt;
    /** What one run places at its end (Thaumcraft's {@code GenCommon.decoUrn}). */
    public static final List<String> TORCHES = new ArrayList<>();
    public static final List<String> KNOWN = new ArrayList<>(List.of("an older place"));

    public static void set(Runnable write) {
        placing = true;
        write.run();
        placing = false;
    }

    public static void lightUp() {
        TORCHES.clear();
        if (KNOWN.size() > 100) KNOWN.clear();
    }
}
