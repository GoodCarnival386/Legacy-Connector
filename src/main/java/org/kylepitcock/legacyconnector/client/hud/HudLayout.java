package org.kylepitcock.legacyconnector.client.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.kylepitcock.legacyconnector.client.ButtonPlacement;
import org.kylepitcock.legacyconnector.core.event.ReflectiveEventBus;
import org.kylepitcock.legacyconnector.v1_7_10.client.RenderContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Legacy HUD overlays, found and kept apart. Every handler of a legacy HUD event (RenderGameOverlayEvent of 1.7.10 and 1.12.2, and the
 * RenderTickEvent that 1.7.10 mods drew their HUDs from) is one overlay per element type: while it runs, the rectangle it draws into is
 * measured (legacy tessellator quads, and every GuiGraphics fill, blit, string and item, see GuiGraphicsHudMeasureMixin). Old mods put their
 * meters where the 1.7.10 HUD was empty, so several of them ended up in the same corner, on top of each other. The layout moves an overlay
 * that collides with another mod's (or, for whole-HUD overlays, with the hotbar, status bars and effect icons) to the nearest free spot
 * (automatic, on by default), or where the player dragged it in {@link HudLayoutScreen} (Options, "Legacy HUD layout"). Moving is a translation
 * of the GUI pose around the handler, so the mod's own code draws everything, only elsewhere. Positions are saved in
 * {@code config/legacyconnector-hud.json}.
 */
public final class HudLayout implements ReflectiveEventBus.HudHook {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/HudLayout");
    private static final String FILE = "legacyconnector-hud.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    static final HudLayout INSTANCE = new HudLayout();
    /** An overlay's shape is the union of what it drew in the current and the previous window. */
    private static final long WINDOW_MS = 1000;
    private static final String TICK = "TICK";

    private HudLayout() {}

    /**
     * One handler's drawing for one element type. Its shape is a list of pieces, rectangles {x, y, width, height} in GUI pixels where the mod
     * draws them: what it draws close together is one piece, what it draws apart (a meter in one corner, a label in another) stays apart, so
     * one handler that draws in two corners does not become one box over half the screen.
     */
    static final class Overlay {
        final String key;
        final String handler;
        final String type;
        final String mod;
        final String label;
        /** Drawn for the whole HUD (ALL, TEXT, render tick), not in place of one vanilla element. */
        final boolean whole;
        List<int[]> window;
        List<int[]> previous;
        long windowStart;
        long lastDrawn;
        List<int[]> sticky;
        /** Last known shape, kept while the overlay is hidden (the editor still shows it). */
        List<int[]> last;
        int dx;
        int dy;
        boolean manual;

        Overlay(String handler, String type, String mod, String label) {
            this.key = handler + "#" + type;
            this.handler = handler;
            this.type = type;
            this.mod = mod;
            this.label = label;
            this.whole = type.equals("ALL") || type.equals("TEXT") || type.equals(TICK);
        }

        boolean active(long now) {
            return sticky != null && now - lastDrawn < WINDOW_MS;
        }
    }

    /** Overlays that move together: one mod's overlays that overlap, as the mod meant them. */
    static final class Cluster {
        final List<Overlay> members = new ArrayList<>();
        /** The members' pieces, where their mods draw them (screen-wide ones left out). */
        final List<int[]> pieces = new ArrayList<>();
        /** The pieces' bounds. */
        int[] rect;
        /**
         * Stays where its mod draws it unless the player moves it: it follows the crosshair, or it also draws over most of the screen (a
         * vignette or helmet view that a move would shift off the edge). Its pieces still keep the other overlays away.
         */
        boolean pinned;
        boolean manual;
        boolean whole = true;
        int dx;
        int dy;

        String label() {
            return members.get(0).label;
        }
    }

    // handler -> element type -> overlay: no key string built per handler and frame
    private static final Map<String, Map<String, Overlay>> OVERLAYS = new HashMap<>();
    private static final List<Overlay> ALL = new ArrayList<>();
    private static final Map<String, int[]> SAVED = new HashMap<>();
    private static boolean auto = true;
    private static long signature;
    private static boolean dirty = true;
    static List<Cluster> clusters = List.of();

    // the measurement of the handler that runs now
    /** Read by the draw paths (RenderContext.quad, GuiGraphicsHudMeasureMixin) on every draw: only true inside a legacy HUD handler. */
    public static boolean measuring;
    /** The pieces the running handler has drawn so far. */
    private static List<int[]> pieces = new ArrayList<>();
    /** Bounds of the draw call being measured. */
    private static double minX, minY, maxX, maxY;
    private static final org.joml.Vector4f CORNER = new org.joml.Vector4f();
    /** Draws closer than this join one piece. */
    private static final int JOIN = 4;
    /** More pieces than this and the closest ones merge: the shape stays cheap to lay out. */
    private static final int MAX_PIECES = 12;

    public static void register() {
        load();
        ReflectiveEventBus.hudHook = INSTANCE;
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, (RenderGuiEvent.Pre e) -> beginFrame());
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) -> {
            if (!(e.getScreen() instanceof net.minecraft.client.gui.screens.options.OptionsScreen options)) return;
            int w = options.width;
            // beside the Done button at the bottom when there is room, else in the top left corner
            int width = Math.min(110, w / 2 - 100 - 8);
            boolean bottom = width >= 60;
            if (!bottom) width = 110;
            e.addListener(Button.builder(Component.translatableWithFallback("legacyconnector.hud.button", "Legacy HUD..."),
                    b -> Minecraft.getInstance().setScreen(new HudLayoutScreen(options)))
                    .bounds(4, bottom ? options.height - 27 : 4, width, 20).build());
        });
    }

    public static boolean auto() {
        return auto;
    }

    public static void setAuto(boolean on) {
        auto = on;
        dirty = true;
    }

    // ---- the bus hook ----

    private static final ClassValue<Boolean> COVERED = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) {
                String n = c.getName();
                if (n.equals("legacyconnector.v1_7_10.net.minecraftforge.client.event.RenderGameOverlayEvent")
                        || n.equals("legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderGameOverlayEvent")
                        || n.equals("legacyconnector.v1_7_10.cpw.mods.fml.common.gameevent.TickEvent$RenderTickEvent")
                        || n.equals("legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.TickEvent$RenderTickEvent")) {
                    return true;
                }
            }
            return false;
        }
    };

    @Override
    public boolean covers(Class<?> eventClass) {
        return COVERED.get(eventClass);
    }

    private static String typeOf(Object event) {
        if (event instanceof legacyconnector.v1_7_10.net.minecraftforge.client.event.RenderGameOverlayEvent e) {
            return e.type == null ? "ALL" : e.type.name();
        }
        if (event instanceof legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderGameOverlayEvent e) {
            return e.getType() == null ? "ALL" : e.getType().name();
        }
        return TICK;
    }

    /** What enter changed, for exit. */
    private record Token(Overlay overlay, GuiGraphics gui, int dx, int dy, boolean framed, boolean wasMeasuring, List<int[]> outer) {}

    private static boolean failed;

    @Override
    public Object enter(Object event, String handler, Object ownerToken) {
        // never the handler's failure: the bus would count it against the handler and drop it after enough of them
        try {
            return failed ? null : enterChecked(event, handler, ownerToken);
        } catch (RuntimeException e) {
            failed = true;
            LOG.error("Legacy HUD layout turned off after an error", e);
            return null;
        }
    }

    private static Object enterChecked(Object event, String handler, Object ownerToken) {
        GuiGraphics gui = RenderContext.gui();
        if (gui == null) return null;
        String type = typeOf(event);
        // a render tick inside a screen draws over that screen (1.12.2 ends it in the screen's drawing): not the HUD
        if (TICK.equals(type) && Minecraft.getInstance().screen != null && !(Minecraft.getInstance().screen instanceof HudLayoutScreen)) return null;
        Overlay o = overlay(handler, type, ownerToken);
        int dx = o.dx, dy = o.dy;
        boolean framed = (dx | dy) != 0;
        if (framed) {
            gui.pose().pushPose();
            gui.pose().translate(dx, dy, 0);
            // a frame of its own, based on the moved pose: legacy code that loads the frame's base matrix keeps the move
            RenderContext.beginGui(gui);
        }
        List<int[]> outer = measuring ? pieces : null;
        boolean was = measuring;
        measuring = true;
        pieces = new ArrayList<>();
        return new Token(o, gui, dx, dy, framed, was, outer);
    }

    @Override
    public void exit(Object token) {
        Token t = (Token) token;
        try {
            if (!pieces.isEmpty()) {
                List<int[]> shape = new ArrayList<>(pieces.size());
                for (int[] p : pieces) shape.add(new int[] {p[0] - t.dx, p[1] - t.dy, p[2], p[3]});
                drawn(t.overlay, shape);
            }
        } finally {
            measuring = t.wasMeasuring;
            pieces = t.outer != null ? t.outer : new ArrayList<>();
            if (t.framed) {
                try {
                    RenderContext.end();
                } finally {
                    t.gui.pose().popPose();
                }
            }
        }
    }

    private static Overlay overlay(String handler, String type, Object ownerToken) {
        Map<String, Overlay> byType = OVERLAYS.computeIfAbsent(handler, k -> new HashMap<>());
        Overlay o = byType.get(type);
        if (o == null) {
            String mod = modId(handler, ownerToken);
            int dot = handler.lastIndexOf('.');
            String cls = dot < 0 ? handler : handler.substring(0, dot);
            String method = dot < 0 ? "" : handler.substring(dot + 1);
            String label = modName(ownerToken, cls) + " (" + cls.substring(cls.lastIndexOf('.') + 1) + "." + method + ", " + type + ")";
            o = new Overlay(handler, type, mod, label);
            int[] saved = SAVED.get(o.key);
            if (saved != null) {
                o.manual = true;
                o.dx = saved[0];
                o.dy = saved[1];
            }
            byType.put(type, o);
            ALL.add(o);
        }
        return o;
    }

    private static String modId(String handler, Object owner) {
        // with the version: a mod and its other-version port in the same pack (both "wizardry") are two mods whose HUDs collide
        if (owner instanceof org.kylepitcock.legacyconnector.v1_7_10.LegacyModContainer1710 c) return "1.7.10:" + c.getModId();
        if (owner instanceof org.kylepitcock.legacyconnector.v1_12_2.LegacyModContainer1122 c) return "1.12.2:" + c.getModId();
        // no owner: the handler's package (its first three parts) stands for the mod
        String[] parts = handler.split("\\.");
        return String.join(".", java.util.Arrays.copyOf(parts, Math.min(3, Math.max(1, parts.length - 2))));
    }

    private static String modName(Object owner, String cls) {
        if (owner instanceof org.kylepitcock.legacyconnector.v1_7_10.LegacyModContainer1710 c && c.getName() != null) return c.getName();
        if (owner instanceof org.kylepitcock.legacyconnector.v1_12_2.LegacyModContainer1122 c && c.getName() != null) return c.getName();
        return cls;
    }

    // ---- measuring ----

    /** A drawn rectangle (local coordinates under {@code m}) of the handler that runs now. */
    public static void mark(org.joml.Matrix4f m, float x0, float y0, float x1, float y1) {
        minX = minY = Double.MAX_VALUE;
        maxX = maxY = -Double.MAX_VALUE;
        point(m, x0, y0);
        point(m, x1, y0);
        point(m, x1, y1);
        point(m, x0, y1);
        addDrawn();
    }

    /** A legacy tessellator quad. */
    public static void markQuad(org.joml.Matrix4f m, double[] a, double[] b, double[] c, double[] d) {
        minX = minY = Double.MAX_VALUE;
        maxX = maxY = -Double.MAX_VALUE;
        point(m, (float) a[0], (float) a[1], (float) a[2]);
        point(m, (float) b[0], (float) b[1], (float) b[2]);
        point(m, (float) c[0], (float) c[1], (float) c[2]);
        point(m, (float) d[0], (float) d[1], (float) d[2]);
        addDrawn();
    }

    private static void addDrawn() {
        if (!(maxX > minX) || !(maxY > minY)) return;
        int x = (int) Math.floor(minX), y = (int) Math.floor(minY);
        addPiece(pieces, new int[] {x, y, (int) Math.ceil(maxX) - x, (int) Math.ceil(maxY) - y});
    }

    /** Adds {@code r} to a shape: it joins every piece it touches (or nearly), and the shape keeps at most MAX_PIECES pieces. */
    static void addPiece(List<int[]> shape, int[] r) {
        int[] joined = r;
        for (boolean again = true; again; ) {
            again = false;
            int[] near = pad(joined, JOIN);
            for (int i = shape.size() - 1; i >= 0; i--) {
                int[] p = shape.get(i);
                if (contains(p, joined)) return; // the common case: drawn again where it was
                if (!ButtonPlacement.overlaps(near, p)) continue;
                joined = union(joined, p);
                shape.remove(i);
                again = true;
            }
        }
        shape.add(joined);
        while (shape.size() > MAX_PIECES) {
            // merge the two pieces whose bounds grow the least
            int bi = 0, bj = 1;
            long best = Long.MAX_VALUE;
            for (int i = 0; i < shape.size(); i++) {
                for (int j = i + 1; j < shape.size(); j++) {
                    int[] u = union(shape.get(i), shape.get(j));
                    long grow = area(u) - area(shape.get(i)) - area(shape.get(j));
                    if (grow < best) {
                        best = grow;
                        bi = i;
                        bj = j;
                    }
                }
            }
            int[] u = union(shape.get(bi), shape.get(bj));
            shape.remove(bj);
            shape.remove(bi);
            addPiece(shape, u);
        }
    }

    private static boolean contains(int[] outer, int[] r) {
        return outer[0] <= r[0] && outer[1] <= r[1] && r[0] + r[2] <= outer[0] + outer[2] && r[1] + r[3] <= outer[1] + outer[3];
    }

    static long area(int[] r) {
        return (long) r[2] * r[3];
    }

    /** The union of two shapes (either may be null). */
    static List<int[]> merge(List<int[]> a, List<int[]> b) {
        if (a == null) return b;
        if (b == null) return a;
        List<int[]> out = new ArrayList<>(a);
        for (int[] r : b) addPiece(out, r);
        return out;
    }

    static int[] bounds(List<int[]> shape) {
        int[] b = null;
        for (int[] r : shape) b = union(b, r);
        return b;
    }

    private static void point(org.joml.Matrix4f m, float x, float y) {
        point(m, x, y, 0);
    }

    private static void point(org.joml.Matrix4f m, float x, float y, float z) {
        CORNER.set(x, y, z, 1).mul(m);
        float w = CORNER.w == 0 ? 1 : CORNER.w;
        double px = CORNER.x / w, py = CORNER.y / w;
        if (!Double.isFinite(px) || !Double.isFinite(py)) return;
        if (px < minX) minX = px;
        if (px > maxX) maxX = px;
        if (py < minY) minY = py;
        if (py > maxY) maxY = py;
    }

    private static void drawn(Overlay o, List<int[]> shape) {
        long now = System.currentTimeMillis();
        o.lastDrawn = now;
        o.window = o.window == null ? shape : merge(o.window, shape);
        if (o.windowStart == 0) o.windowStart = now;
        o.sticky = merge(o.previous, o.window);
        o.last = o.sticky;
    }

    static int[] union(int[] a, int[] b) {
        if (a == null) return b;
        if (b == null) return a;
        int x = Math.min(a[0], b[0]), y = Math.min(a[1], b[1]);
        return new int[] {x, y, Math.max(a[0] + a[2], b[0] + b[2]) - x, Math.max(a[1] + a[3], b[1] + b[3]) - y};
    }

    // ---- layout ----

    /** Start of a HUD frame: roll the measuring windows and lay the overlays out again if anything moved or changed size. */
    static void beginFrame() {
        long now = System.currentTimeMillis();
        long sig = 17;
        var window = Minecraft.getInstance().getWindow();
        int w = window.getGuiScaledWidth(), h = window.getGuiScaledHeight();
        sig = sig * 31 + w;
        sig = sig * 31 + h;
        sig = sig * 31 + (auto ? 1 : 0);
        for (Overlay o : ALL) {
            if (o.windowStart != 0 && now - o.windowStart >= WINDOW_MS) {
                o.previous = o.window;
                o.window = null;
                o.windowStart = now;
                o.sticky = o.previous;
            }
            if (!o.active(now)) continue;
            sig = sig * 31 + o.key.hashCode();
            for (int[] r : o.sticky) sig = sig * 31 + java.util.Arrays.hashCode(r);
            sig = sig * 31 + (o.manual ? o.dx * 7919L + o.dy : 0);
        }
        sig = sig * 31 + vanillaSignature();
        if (sig != signature || dirty) {
            signature = sig;
            dirty = false;
            layout(now, w, h, false);
        }
    }

    static void invalidate() {
        dirty = true;
    }

    /** A piece drawn over most of the screen: a vignette, a helmet, portal or scope view. Not a place on the HUD, so not part of the shape. */
    static boolean screenWide(int[] r, int w, int h) {
        return area(r) > (long) w * h / 4;
    }

    /** A small piece centred on the crosshair (a charge ring, a hit marker): it belongs there. */
    static boolean onCrosshair(int[] r, int w, int h) {
        if (area(r) > (long) w * h / 16) return false;
        double cx = r[0] + r[2] / 2.0, cy = r[1] + r[3] / 2.0;
        return Math.abs(cx - w / 2.0) <= Math.max(3, r[2] / 8.0) && Math.abs(cy - h / 2.0) <= Math.max(3, r[3] / 8.0);
    }

    /** One overlay's part of a cluster: its pieces without the screen-wide ones, and whether it must stay where it is. */
    private record Part(Overlay overlay, List<int[]> pieces, boolean pinned) {}

    /** Clusters of the overlays to lay out: the active ones, or (for the editor) every overlay that has ever drawn. */
    static List<Cluster> cluster(long now, int w, int h, boolean known) {
        List<Part> parts = new ArrayList<>();
        for (Overlay o : ALL) {
            List<int[]> shape = known ? o.last : o.active(now) ? o.sticky : null;
            if (shape == null) continue;
            List<int[]> kept = new ArrayList<>(shape.size());
            boolean pinned = false;
            for (int[] r : shape) {
                if (r[2] <= 0 || r[3] <= 0) continue;
                if (screenWide(r, w, h)) {
                    pinned = true;
                    continue;
                }
                if (onCrosshair(r, w, h)) pinned = true;
                kept.add(r);
            }
            if (kept.isEmpty()) continue;
            parts.add(new Part(o, kept, pinned));
        }
        parts.sort(Comparator.comparing((Part p) -> p.overlay.key));
        List<Cluster> out = new ArrayList<>();
        for (Part p : parts) {
            Cluster joined = null;
            for (Cluster c : out) {
                if (!c.members.get(0).mod.equals(p.overlay.mod) || !touches(c.pieces, p.pieces, 1)) continue;
                if (joined == null) {
                    joined = c;
                    c.members.add(p.overlay);
                    c.pieces.addAll(p.pieces);
                    c.pinned |= p.pinned;
                } else {
                    // p bridges two clusters of its mod
                    joined.members.addAll(c.members);
                    joined.pieces.addAll(c.pieces);
                    joined.pinned |= c.pinned;
                    c.members.clear();
                }
            }
            out.removeIf(c -> c.members.isEmpty());
            if (joined == null) {
                Cluster c = new Cluster();
                c.members.add(p.overlay);
                c.pieces.addAll(p.pieces);
                c.pinned = p.pinned;
                out.add(c);
            }
        }
        for (Cluster c : out) {
            c.rect = bounds(c.pieces);
            for (Overlay o : c.members) {
                if (o.manual && !c.manual) {
                    c.manual = true;
                    c.dx = o.dx;
                    c.dy = o.dy;
                }
                c.whole &= o.whole;
            }
        }
        return out;
    }

    private static boolean touches(List<int[]> a, List<int[]> b, int p) {
        for (int[] r : a) {
            int[] padded = pad(r, p);
            for (int[] s : b) if (ButtonPlacement.overlaps(padded, s)) return true;
        }
        return false;
    }

    static List<int[]> shifted(List<int[]> shape, int dx, int dy) {
        List<int[]> out = new ArrayList<>(shape.size());
        for (int[] r : shape) out.add(new int[] {r[0] + dx, r[1] + dy, r[2], r[3]});
        return out;
    }

    static void layout(long now, int w, int h, boolean known) {
        List<Cluster> list = cluster(now, w, h, known);
        List<int[]> placed = new ArrayList<>();
        // the player's places first, then what stays where its mod draws it; both keep the others away
        for (Cluster c : list) {
            if (!c.manual) continue;
            int[] at = clamp(new int[] {c.rect[0] + c.dx, c.rect[1] + c.dy, c.rect[2], c.rect[3]}, w, h);
            apply(c, at[0] - c.rect[0], at[1] - c.rect[1]);
            placed.addAll(shifted(c.pieces, c.dx, c.dy));
        }
        for (Cluster c : list) {
            if (c.manual || !c.pinned) continue;
            apply(c, 0, 0);
            placed.addAll(c.pieces);
        }
        List<int[]> vanilla = vanillaRegions(w, h);
        for (Cluster c : list) {
            if (c.manual || c.pinned) continue;
            int[] move = {0, 0};
            if (auto) {
                List<int[]> blockers = new ArrayList<>(placed);
                if (c.whole) blockers.addAll(vanilla);
                move = freeSpot(c.pieces, c.rect, blockers, w, h);
            }
            apply(c, move[0], move[1]);
            placed.addAll(shifted(c.pieces, move[0], move[1]));
        }
        clusters = list;
    }

    private static void apply(Cluster c, int dx, int dy) {
        c.dx = dx;
        c.dy = dy;
        for (Overlay o : c.members) {
            o.dx = dx;
            o.dy = dy;
        }
    }

    static int[] clamp(int[] r, int w, int h) {
        int x = Math.max(0, Math.min(r[0], w - r[2]));
        int y = Math.max(0, Math.min(r[1], h - r[3]));
        return new int[] {x, y, r[2], r[3]};
    }

    private static int[] pad(int[] r, int p) {
        return new int[] {r[0] - p, r[1] - p, r[2] + 2 * p, r[3] + 2 * p};
    }

    private static boolean free(List<int[]> shape, int dx, int dy, List<int[]> blockers) {
        for (int[] r : shape) {
            int[] padded = {r[0] + dx - 1, r[1] + dy - 1, r[2] + 2, r[3] + 2};
            for (int[] b : blockers) if (ButtonPlacement.overlaps(padded, b)) return false;
        }
        return true;
    }

    /**
     * The smallest move {dx, dy} that puts every piece of the shape clear of the blockers and keeps its bounds on the screen: none when
     * where the mod draws it is free, else one that sets a piece beside the edge of something in the way, or the shape against a screen edge.
     */
    static int[] freeSpot(List<int[]> shape, int[] bounds, List<int[]> blockers, int w, int h) {
        if (free(shape, 0, 0, blockers)) return new int[] {0, 0};
        java.util.Set<Integer> xs = new java.util.HashSet<>(), ys = new java.util.HashSet<>();
        xs.add(0);
        ys.add(0);
        for (int[] r : shape) {
            for (int[] b : blockers) {
                xs.add(b[0] + b[2] + 2 - r[0]);
                xs.add(b[0] - r[2] - 2 - r[0]);
                ys.add(b[1] + b[3] + 2 - r[1]);
                ys.add(b[1] - r[3] - 2 - r[1]);
            }
        }
        xs.add(2 - bounds[0]);
        xs.add(w - bounds[2] - 2 - bounds[0]);
        ys.add(2 - bounds[1]);
        ys.add(h - bounds[3] - 2 - bounds[1]);
        int[] sx = byDistance(xs), sy = byDistance(ys);
        int[] best = null;
        long bestDistance = Long.MAX_VALUE;
        for (int dx : sx) {
            if ((long) dx * dx >= bestDistance) break;
            if (bounds[0] + dx < 0 || bounds[0] + bounds[2] + dx > w) continue;
            for (int dy : sy) {
                long d = (long) dx * dx + (long) dy * dy;
                if (d >= bestDistance) break;
                if (bounds[1] + dy < 0 || bounds[1] + bounds[3] + dy > h) continue;
                if (!free(shape, dx, dy, blockers)) continue;
                best = new int[] {dx, dy};
                bestDistance = d;
            }
        }
        return best != null ? best : new int[] {0, 0};
    }

    private static int[] byDistance(java.util.Set<Integer> values) {
        return values.stream().sorted(Comparator.comparingInt(Math::abs)).mapToInt(Integer::intValue).toArray();
    }

    /** The vanilla HUD: hotbar and status bars, and the effect icons in the top right corner. */
    static List<int[]> vanillaRegions(int w, int h) {
        List<int[]> out = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return out;
        boolean bars = mc.gameMode != null && mc.gameMode.canHurtPlayer();
        int top = bars ? h - 22 - 39 : h - 22 - 7;
        out.add(new int[] {w / 2 - 91 - 1, top, 182 + 2, h - top});
        int good = 0, bad = 0;
        for (var effect : mc.player.getActiveEffects()) {
            if (!effect.showIcon()) continue;
            if (effect.getEffect().value().isBeneficial()) good++;
            else bad++;
        }
        int n = Math.max(good, bad);
        if (n > 0) out.add(new int[] {w - 25 * n - 2, 0, 25 * n + 2, bad > 0 ? 52 : 26});
        return out;
    }

    private static long vanillaSignature() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        long s = mc.gameMode != null && mc.gameMode.canHurtPlayer() ? 1 : 2;
        for (var effect : mc.player.getActiveEffects()) if (effect.showIcon()) s = s * 31 + (effect.getEffect().value().isBeneficial() ? 3 : 5);
        return s;
    }

    // ---- the editor's changes ----

    /** The player placed the cluster: its members keep this offset from where their mod draws them. */
    static void place(Cluster c, int dx, int dy) {
        c.manual = true;
        c.dx = dx;
        c.dy = dy;
        for (Overlay o : c.members) {
            o.manual = true;
            o.dx = dx;
            o.dy = dy;
            SAVED.put(o.key, new int[] {dx, dy});
        }
        dirty = true;
    }

    static void reset(Cluster c) {
        c.manual = false;
        for (Overlay o : c.members) {
            o.manual = false;
            o.dx = 0;
            o.dy = 0;
            SAVED.remove(o.key);
        }
        dirty = true;
    }

    static void resetAll() {
        for (Overlay o : ALL) {
            o.manual = false;
            o.dx = 0;
            o.dy = 0;
        }
        SAVED.clear();
        dirty = true;
    }

    // ---- the file ----

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(FILE);
    }

    private static void load() {
        Path f = file();
        if (!Files.isRegularFile(f)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            if (root.has("auto")) auto = root.get("auto").getAsBoolean();
            if (root.has("offsets")) {
                for (var e : root.getAsJsonObject("offsets").entrySet()) {
                    JsonArray a = e.getValue().getAsJsonArray();
                    SAVED.put(e.getKey(), new int[] {a.get(0).getAsInt(), a.get(1).getAsInt()});
                }
            }
        } catch (Exception e) {
            LOG.warn("Could not read {}: {}", f, e.toString());
        }
    }

    static void save() {
        JsonObject root = new JsonObject();
        root.addProperty("auto", auto);
        JsonObject offsets = new JsonObject();
        SAVED.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            JsonArray a = new JsonArray();
            a.add(e.getValue()[0]);
            a.add(e.getValue()[1]);
            offsets.add(e.getKey(), a);
        });
        root.add("offsets", offsets);
        try {
            Files.writeString(file(), GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception e) {
            LOG.warn("Could not write {}: {}", file(), e.toString());
        }
    }
}
