package testheap;

import java.lang.management.ManagementFactory;
import java.lang.ref.SoftReference;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A small program for HeapPathsTest: one live server and old ones held in different ways; writes its own heap to the file it is given. */
public final class HeldWorlds {
    public static final class Server {
        final List<Level> levels = new ArrayList<>();

        Server() {
            levels.add(new Level(this));
        }
    }

    public static final class Level {
        final Server server;

        Level(Server server) {
            this.server = server;
        }
    }

    public static final class Game {
        static final Game instance = new Game();
        Server current;
    }

    /** A wrapper of a level, as a mod's or the layer's. */
    public static final class View {
        final Level level;
        final Map<String, Object> more = new HashMap<>();

        View(Level level) {
            this.level = level;
        }
    }

    static final Map<String, Object> VIEWS = new HashMap<>();
    static final ThreadLocal<Object> LAST = new ThreadLocal<>();
    static WeakReference<Object> weak;
    static SoftReference<Object> soft;

    public static void main(String[] args) throws Exception {
        Game.instance.current = new Server();
        VIEWS.put("a", new View(new Server().levels.get(0)));
        LAST.set(new Server());
        weak = new WeakReference<>(new Server());
        soft = new SoftReference<>(new Server());
        ManagementFactory.getPlatformMXBean(com.sun.management.HotSpotDiagnosticMXBean.class).dumpHeap(args[0], true);
    }
}
