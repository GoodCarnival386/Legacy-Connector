package oldmod;

import java.util.HashMap;
import java.util.Map;

/** An old generator that works with static fields of another class of its mod. */
public class OldSilo {
    public final Map<String, String> rooms = new HashMap<>();

    public void generate(Runnable write) {
        OldMachine.everBuilt = true;
        OldMachine.target = this;
        OldMachine.rotation = write.hashCode() | 1;
        OldMachine.TORCHES.add("a torch");
        OldMachine.KNOWN.add("this place");
        rooms.put("hall", "door");
        OldMachine.set(write);
        OldMachine.lightUp();
        rooms.clear();
        OldMachine.rotation = 0;
        OldMachine.target = null;
    }
}
