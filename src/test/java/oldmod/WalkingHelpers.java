package oldmod;

import java.util.ArrayList;
import java.util.List;
import org.kylebeep.legacyconnector.core.RegistryWalk;

/** Helpers of an old mod, outside the layer's packages, that go through a registry for {@code RegistryWalkTest}. */
public final class WalkingHelpers {
    private WalkingHelpers() {}

    /** Fills its table the first time it is used. */
    public static final class Table {
        public static final List<String> ALL = new ArrayList<>();

        static {
            RegistryWalk.starts();
            ALL.add("stone");
        }
    }

    /** Keeps the list itself: nobody could give it back what it held. */
    public static final class Keeper {
        private List<String> kept;

        public List<String> list() {
            if (kept == null) {
                kept = new ArrayList<>();
                RegistryWalk.starts();
                kept.add("stone");
            }
            return kept;
        }
    }
}
