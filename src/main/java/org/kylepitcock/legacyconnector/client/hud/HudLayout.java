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
import java.util.LinkedHashMap;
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
    /** An overlay's rectangle is the union of what it drew in the current and the previous window. */
    private static final long WINDOW_MS = 1000;
    private static final String TICK = "TICK";

    private HudLayout() {}

    /** One handler's drawing for one element type. Rectangles are {x, y, width, height} in GUI pixels, where the mod draws them. */
    static final class Overlay {
        final String key;
        final String handler;
        final String type;
        final String mod;
        final String label;
        /** Drawn for the whole HUD (ALL, TEXT, render tick), not in place of one vanilla element. */
        final boolean whole;
        int[] window;
        int[] previous;
        long windowStart;
        long lastDrawn;
        int[] sticky;
        /** Last known rectangle, kept while the overlay is hidden (the editor still shows it). */
        int[] last;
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
        int[] rect;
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
    private static double minX, minY, maxX, maxY;
    private static final org.joml.Vector4f CORNER = new org.joml.Vector4f();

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
    private record Token(Overlay overlay, GuiGraphics gui, int dx, int dy, boolean framed, boolean wasMeasuring, double[] outer) {}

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
        double[] outer = measuring ? new double[] {minX, minY, maxX, maxY} : null;
        boolean was = measuring;
        measuring = true;
        minX = minY = Double.MAX_VALUE;
        maxX = maxY = -Double.MAX_VALUE;
        return new Token(o, gui, dx, dy, framed, was, outer);
    }

    @Override
    public void exit(Object token) {
        Token t = (Token) token;
        try {
            if (maxX > minX && maxY > minY) {
                int x = (int) Math.floor(minX) - t.dx, y = (int) Math.floor(minY) - t.dy;
                drawn(t.overlay, new int[] {x, y, (int) Math.ceil(maxX) - t.dx - x, (int) Math.ceil(maxY) - t.dy - y});
            }
        } finally {
            measuring = t.wasMeasuring;
            if (t.outer != null) {
                minX = t.outer[0];
                minY = t.outer[1];
                maxX = t.outer[2];
                maxY = t.outer[3];
            }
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
        if (owner instanceof org.kylepitcock.legacyconnector.v1_7_10.LegacyModContainer1710 c) return c.getModId();
        if (owner instanceof org.kylepitcock.legacyconnector.v1_12_2.LegacyModContainer1122 c) return c.getModId();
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
        point(m, x0, y0);
        point(m, x1, y0);
        point(m, x1, y1);
        point(m, x0, y1);
    }

    /** A legacy tessellator quad. */
    public static void markQuad(org.joml.Matrix4f m, double[] a, double[] b, double[] c, double[] d) {
        point(m, (float) a[0], (float) a[1], (float) a[2]);
        point(m, (float) b[0], (float) b[1], (float) b[2]);
        point(m, (float) c[0], (float) c[1], (float) c[2]);
        point(m, (float) d[0], (float) d[1], (float) d[2]);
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

    private static void drawn(Overlay o, int[] r) {
        long now = System.currentTimeMillis();
        o.lastDrawn = now;
        o.window = union(o.window, r);
        if (o.windowStart == 0) o.windowStart = now;
        o.sticky = union(o.previous, o.window);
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
            sig = sig * 31 + java.util.Arrays.hashCode(o.sticky);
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

    /** Clusters of the overlays to lay out: the active ones, or (for the editor) every overlay that has ever drawn. */
    static List<Cluster> cluster(long now, int w, int h, boolean known) {
        List<Overlay> list = new ArrayList<>();
        for (Overlay o : ALL) {
            int[] r = known ? o.last : o.active(now) ? o.sticky : null;
            if (r == null || r[2] <= 0 || r[3] <= 0) continue;
            // full-screen effects (vignettes, helmet and portal overlays) and things anchored to the crosshair stay where they are
            if ((long) r[2] * r[3] > (long) w * h / 4) continue;
            if (r[0] <= w / 2 && w / 2 < r[0] + r[2] && r[1] <= h / 2 && h / 2 < r[1] + r[3]) continue;
            list.add(o);
        }
        list.sort(Comparator.comparing((Overlay o) -> o.key));
        List<Cluster> out = new ArrayList<>();
        Map<Overlay, Cluster> of = new LinkedHashMap<>();
        for (Overlay o : list) {
            int[] r = known ? o.last : o.sticky;
            Cluster joined = null;
            for (Cluster c : out) {
                if (!c.members.get(0).mod.equals(o.mod) || !ButtonPlacement.overlaps(pad(c.rect, 1), r)) continue;
                if (joined == null) {
                    joined = c;
                    c.members.add(o);
                    c.rect = union(c.rect, r);
                } else {
                    // o bridges two clusters of its mod
                    joined.members.addAll(c.members);
                    joined.rect = union(joined.rect, c.rect);
                    c.members.clear();
                }
            }
            out.removeIf(c -> c.members.isEmpty());
            if (joined == null) {
                Cluster c = new Cluster();
                c.members.add(o);
                c.rect = r;
                out.add(c);
            }
        }
        for (Cluster c : out) {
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

    static void layout(long now, int w, int h, boolean known) {
        List<Cluster> list = cluster(now, w, h, known);
        List<int[]> placed = new ArrayList<>();
        for (Cluster c : list) {
            if (!c.manual) continue;
            int[] at = clamp(new int[] {c.rect[0] + c.dx, c.rect[1] + c.dy, c.rect[2], c.rect[3]}, w, h);
            apply(c, at[0] - c.rect[0], at[1] - c.rect[1]);
            placed.add(at);
        }
        List<int[]> vanilla = vanillaRegions(w, h);
        for (Cluster c : list) {
            if (c.manual) continue;
            int[] at = c.rect;
            if (auto) {
                List<int[]> blockers = new ArrayList<>(placed);
                if (c.whole) blockers.addAll(vanilla);
                at = freeSpot(c.rect, blockers, w, h);
            }
            apply(c, at[0] - c.rect[0], at[1] - c.rect[1]);
            placed.add(at);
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

    private static boolean free(int[] r, List<int[]> blockers) {
        int[] padded = pad(r, 1);
        for (int[] b : blockers) if (ButtonPlacement.overlaps(padded, b)) return false;
        return true;
    }

    /** Where the mod drew it when that is free, else the nearest free spot along the edges of what is in the way. */
    static int[] freeSpot(int[] r, List<int[]> blockers, int w, int h) {
        if (free(r, blockers)) return r;
        List<Integer> xs = new ArrayList<>(List.of(r[0]));
        List<Integer> ys = new ArrayList<>(List.of(r[1]));
        for (int[] b : blockers) {
            xs.add(b[0] + b[2] + 2);
            xs.add(b[0] - r[2] - 2);
            ys.add(b[1] + b[3] + 2);
            ys.add(b[1] - r[3] - 2);
        }
        xs.add(2);
        xs.add(w - r[2] - 2);
        ys.add(2);
        ys.add(h - r[3] - 2);
        int[] best = null;
        long bestDistance = Long.MAX_VALUE;
        for (int x : xs) {
            if (x < 0 || x + r[2] > w) continue;
            for (int y : ys) {
                if (y < 0 || y + r[3] > h) continue;
                long dx = x - r[0], dy = y - r[1];
                long d = dx * dx + dy * dy;
                if (d >= bestDistance) continue;
                int[] at = {x, y, r[2], r[3]};
                if (!free(at, blockers)) continue;
                best = at;
                bestDistance = d;
            }
        }
        return best != null ? best : r;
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
