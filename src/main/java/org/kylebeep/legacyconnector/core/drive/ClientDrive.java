package org.kylebeep.legacyconnector.core.drive;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLPaths;
import org.kylebeep.legacyconnector.core.ServerPlayerScript;
import org.kylebeep.legacyconnector.core.client.TranslatedRenderGuard;
import org.kylebeep.legacyconnector.core.degraded.GapEvents;
import org.kylebeep.legacyconnector.core.degraded.Gaps;
import org.kylebeep.legacyconnector.core.drive.DriveEngine.Script;
import org.kylebeep.legacyconnector.core.drive.DriveEngine.Step;
import org.kylebeep.legacyconnector.core.drive.DrivePlan.Kind;
import org.kylebeep.legacyconnector.core.drive.DrivePlan.Subject;

/**
 * The client's part of the driver, started by the test client's control command {@code drive <modid,...> [minutes] [screens]} (never in a player's
 * game). First the server part runs, watched from above so that the mods' entities and blocks are drawn. Then the client's own side is looked at:
 * every item's tooltip, item and block models and their textures ({@link ClientLooks}), every item hovered in the inventory, every mod key pressed
 * once, and each block, item and entity placed, held or spawned before the real player, so that it and its renderer are drawn, and used, so that
 * every window is drawn once, its slots hovered, its widgets clicked and a key typed, all through the client's own mouse and keyboard handlers. A
 * picture is kept only of what is flagged. A crash while drawing ends the game: the last "DRIVE" line names what was being looked at.
 */
public final class ClientDrive {
    private static final int SCREEN_X = 30000, SCREEN_Y = 200, SCREEN_Z = 30200;
    private static final int BATCH = 36;
    private static final int MOST_PICTURES = 24, MOST_KEYS = 24;
    private static final int MOST_SLOTS = 64, MOST_CLICKS = 40, MOST_REOPENS = 6;
    private static final Pattern LEAVES_THE_GAME = Pattern.compile("(?i)wiki|discord|patreon|github|curseforge|modrinth|website|\\blink\\b|\\burl\\b|quit|disconnect|report|donat");

    private final String mod;
    private final Set<String> mods;
    private final File pictures;
    private final long deadline;
    private final Deque<Script> early = new ArrayDeque<>();
    /** Renderers that had already been left out before this drive. */
    private final Set<Class<?>> failedBefore = new HashSet<>();
    private final Set<ResourceLocation> noHover = new HashSet<>();
    private int pictureCount;
    private final int budget;
    private final MinecraftServer server;
    private final DriveReport report = new DriveReport();
    private final Set<String> screens = new HashSet<>();
    private final List<List<Item>> batches = new ArrayList<>();
    private DrivePlan plan;
    private DriveEngine engine;
    private Gaps.Result before;
    private Vec3 home;
    private GameType homeMode;
    private int ticks;
    private int batch;
    private int reopens;
    private volatile boolean asked;

    /** @param screensOnly leave the server part out (a {@code drive-*} suite covers it), so that all the time goes to the screens */
    public ClientDrive(Minecraft mc, String mod, int minutes, boolean screensOnly, File pictures) {
        this.mod = mod;
        this.mods = Set.of(mod.split(","));
        this.pictures = pictures;
        // a machine that cannot keep up gets its ticks' time and a quarter, no more
        this.deadline = System.currentTimeMillis() + Math.max(1, minutes) * 75_000L;
        // half of the ticks is the server part's
        this.budget = Math.max(1, minutes) * (screensOnly ? 1200 : 600);
        this.server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) throw new IllegalStateException("drive needs a singleplayer world");
        ServerPlayerScript.register();
        server.execute(() -> {
            ServerPlayer p = player();
            home = p.position();
            homeMode = p.gameMode.getGameModeForPlayer();
            if (screensOnly) {
                asked = true;
                return;
            }
            p.setGameMode(GameType.SPECTATOR);
            // above the middle of the driver's area, looking down: what it spawns and places is drawn
            p.teleportTo(server.overworld(), DriveStage.X + DriveStage.SIDE * DriveStage.SPACING / 2.0, DriveStage.Y + 45, DriveStage.Z + DriveStage.SIDE * DriveStage.SPACING / 2.0, 0, 90);
            Drive.command(server, mod, budget);
            asked = true;
        });
    }

    private ServerPlayer player() {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** One client tick; the answer of the command when all is done, else null. */
    public String tick(Minecraft mc) {
        ticks++;
        if (engine == null) {
            if (!asked || Drive.running()) {
                if (ticks > budget * 4 + 12_000) return "error: the server part of the driver did not end";
                return null;
            }
            begin();
        }
        if (engine.tick()) return null;
        return end(mc);
    }

    private void begin() {
        before = GapEvents.result();
        List<Subject> subjects = new ArrayList<>();
        List<Item> items = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet().stream().sorted().toList()) {
            if (!mods.contains(id.getNamespace())) continue;
            Item item = BuiltInRegistries.ITEM.get(id);
            items.add(item);
            if (!(item instanceof BlockItem)) subjects.add(new Subject(id.getNamespace(), Kind.ITEM, id.toString(), item.getClass().getName(), 0));
        }
        for (int i = 0; i < items.size(); i += BATCH) batches.add(items.subList(i, Math.min(items.size(), i + BATCH)));
        List<ResourceLocation> blocks = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.BLOCK.keySet().stream().sorted().toList()) {
            if (!mods.contains(id.getNamespace())) continue;
            blocks.add(id);
            Block b = BuiltInRegistries.BLOCK.get(id);
            // blocks with a block entity are where windows are
            subjects.add(new Subject(id.getNamespace(), Kind.BLOCK, id.toString(), b.getClass().getName(), b instanceof EntityBlock ? 1 : 0));
        }
        for (ResourceLocation id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            if (mods.contains(id.getNamespace())) subjects.add(new Subject(id.getNamespace(), Kind.ENTITY, id.toString(), id.toString(), 0));
        }
        plan = new DrivePlan(subjects);
        failedBefore.addAll(TranslatedRenderGuard.failures().keySet());
        for (int i = 0; i < blocks.size(); i += BATCH) early.add(models(i / BATCH, blocks.subList(i, Math.min(blocks.size(), i + BATCH))));
        early.add(keys());
        engine = new DriveEngine(1, budget, place -> System.currentTimeMillis() > deadline ? null
                : batch < batches.size() ? tooltips(batch++) : early.isEmpty() ? next() : early.poll(),
                (script, step, t) -> {
                    String of = script.subject.mod();
                    String line = report.failed(of, script.subject.id(), "screen: " + step, t);
                    if (line != null) Drive.LOG.warn(line, t);
                });
        Drive.LOG.info("DRIVE CLIENT START {}: {} items to hover, {} blocks, {} things that may open a screen, {} ticks", mod, items.size(), blocks.size(),
                subjects.size(), budget);
    }

    private static Step step(String name, int pause, Consumer<Script> action) {
        return new Step(name, false, false, pause, action::accept);
    }

    /** Something done on the server's thread; what it threw is rethrown by the step after it. */
    private void onServer(Script script, String name, int pause, Runnable action) {
        CompletableFuture<?>[] done = {null};
        script.add(step(name, pause, x -> done[0] = server.submit(action)));
        script.add(step(name, 0, x -> done[0].join()));
    }

    /** The player in survival on a floor of its own, with empty pockets. Returns where what is used stands. */
    private BlockPos setUp() {
        ServerLevel level = server.overworld();
        ServerPlayer p = player();
        BlockPos stand = new BlockPos(SCREEN_X, SCREEN_Y, SCREEN_Z);
        p.closeContainer();
        p.setGameMode(GameType.SURVIVAL);
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
        for (BlockPos at : BlockPos.betweenClosed(stand.offset(-2, -1, -3), stand.offset(6, 4, 3))) {
            level.setBlock(at, (at.getY() < SCREEN_Y ? Blocks.STONE : Blocks.AIR).defaultBlockState(), flags);
        }
        for (Entity e : level.getEntitiesOfClass(Entity.class, new net.minecraft.world.phys.AABB(stand).inflate(12),
                e -> !(e instanceof net.minecraft.world.entity.player.Player))) e.discard();
        p.getInventory().clearContent();
        p.getInventory().selected = 0;
        // looking east and a little down, at what stands two blocks away
        p.teleportTo(level, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 25);
        return stand.east(2);
    }

    private Script tooltips(int n) {
        Script script = new Script(new Subject(mod, Kind.ITEM, "tooltips " + n, "", 0));
        script.add(step("tooltips and item models", 1, x -> {
            for (Item item : batches.get(n)) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                if (!ClientLooks.item(report, id)) noHover.add(id);
            }
        }));
        onServer(script, "fill the inventory", 10, () -> {
            setUp();
            List<Item> items = batches.get(n);
            for (int i = 0; i < items.size(); i++) {
                if (!noHover.contains(BuiltInRegistries.ITEM.getKey(items.get(i)))) player().getInventory().setItem(i, new ItemStack(items.get(i)));
            }
        });
        script.add(step("open the inventory", 5, x -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player))));
        script.add(step("hover", 1, x -> {
            if (!(Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> screen)) return;
            List<Step> hovers = new ArrayList<>();
            for (var slot : screen.getMenu().slots) {
                if (!slot.hasItem()) continue;
                String what = BuiltInRegistries.ITEM.getKey(slot.getItem().getItem()).toString();
                hovers.add(step("tooltip of " + what, 1, y -> mouseTo(screen.getGuiLeft() + slot.x + 8, screen.getGuiTop() + slot.y + 8)));
            }
            hovers.add(step("look for the missing texture", 2, y -> looks("tooltips-picture", mod, "tooltips_" + n)));
            x.then(hovers);
        }));
        script.add(step("tidy", 2, x -> close()));
        return script;
    }

    private Script models(int n, List<ResourceLocation> blocks) {
        Script script = new Script(new Subject(mod, Kind.BLOCK, "models_" + n, "", 0));
        script.add(step("block models", 1, x -> blocks.forEach(id -> ClientLooks.block(report, id))));
        return script;
    }

    /** Every mod's key once; one without a key gets one for the time of its press. */
    private Script keys() {
        Script script = new Script(new Subject(mod, Kind.ITEM, "keys", "", 0));
        onServer(script, "set up", 5, this::setUp);
        for (KeyMapping key : ClientLooks.modKeys(Minecraft.getInstance().options).stream().limit(MOST_KEYS).toList()) {
            String name = "key:" + key.getName().replace(' ', '_');
            InputConstants.Key[] pressed = {null};
            boolean[] given = {false};
            script.add(step("press " + name, 3, x -> {
                Drive.LOG.info("DRIVE screen {} (pressed)", name);
                if (key.isUnbound()) {
                    key.setKey(InputConstants.Type.KEYSYM.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_F13));
                    KeyMapping.resetMapping();
                    given[0] = true;
                }
                pressed[0] = key.getKey();
                ClientLooks.key(pressed[0], true);
            }));
            script.add(step("release " + name, 5, x -> {
                if (pressed[0] != null) ClientLooks.key(pressed[0], false);
            }));
            script.add(step("after " + name, 2, x -> {
                if (given[0]) {
                    key.setKey(InputConstants.UNKNOWN);
                    KeyMapping.resetMapping();
                }
                Screen screen = Minecraft.getInstance().screen;
                if (screen != null && screens.add(screen.getClass().getName())) {
                    Drive.LOG.info("DRIVE screen {} {}", name, screen.getClass().getName());
                    List<Step> seen = new ArrayList<>();
                    seen.add(step("draw", 10, y -> {}));
                    seen.add(step("look for the missing texture", 1, y -> looks("window-texture", mod, name)));
                    seen.add(step("close", 2, y -> close()));
                    x.then(seen);
                } else close();
            }));
        }
        return script;
    }

    /** The picture as it was last drawn: kept, and said, when the missing texture is on it. */
    private void looks(String check, String of, String object) {
        try (NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())) {
            int pixels = ClientLooks.magentaPixels(image);
            String nothing = null;
            if (pixels >= ClientLooks.MISSING_PIXELS) {
                nothing = pixels + " pixels of the missing texture";
                if (pictureCount < MOST_PICTURES) {
                    String file = "drive-" + check + "-" + object.replaceAll("[^a-zA-Z0-9_.-]", "_") + ".png";
                    image.writeToFile(new File(pictures, file));
                    pictureCount++;
                    nothing += ", see " + file;
                }
            }
            report.observed(check, of, object, nothing);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Renderers the guard left out since the drive began, as failures of what was being looked at. */
    private void renderers(String of, String object) {
        TranslatedRenderGuard.failures().forEach((renderer, t) -> {
            if (!failedBefore.add(renderer)) return;
            String line = report.failed(of, object, "client render by " + renderer.getSimpleName(), t);
            if (line != null) Drive.LOG.warn(line);
        });
    }

    private Script next() {
        Subject s = plan.next();
        if (s == null) return null;
        Script script = new Script(s);
        ResourceLocation id = ResourceLocation.parse(s.id());
        int[] entity = {-1};
        reopens = 0;
        script.add(step("name it", 0, x -> Drive.LOG.info("DRIVE {} {} ({} left)", s.kind().name().toLowerCase(java.util.Locale.ROOT), s.id(), plan.left())));
        onServer(script, "set up", 5, () -> {
            BlockPos at = setUp();
            ServerLevel level = server.overworld();
            ItemStack coal = new ItemStack(Items.COAL, 64);
            if (s.kind() == Kind.BLOCK) {
                level.setBlock(at, BuiltInRegistries.BLOCK.get(id).defaultBlockState(), Block.UPDATE_ALL);
                player().getInventory().setItem(9, coal);
            } else if (s.kind() == Kind.ITEM) {
                player().getInventory().setItem(0, new ItemStack(BuiltInRegistries.ITEM.get(id)));
            } else {
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
                Entity e = type.spawn(level, at, MobSpawnType.SPAWN_EGG);
                if (e instanceof Mob mob) mob.setNoAi(true);
                entity[0] = e == null ? -1 : e.getId();
            }
        });
        Consumer<Script> open = x -> open(s, entity[0]);
        script.add(step("open", 7, open));
        script.add(step("look at the screen", 1, x -> {
            Screen screen = Minecraft.getInstance().screen;
            renderers(s.mod(), s.id());
            if (screen == null) {
                // the block in the world, the item in the hand, the entity before the player: drawn since the last step
                looks("world-texture", s.mod(), s.id());
                return;
            }
            if (!screens.add(screen.getClass().getName())) return; // done with another thing
            Drive.LOG.info("DRIVE screen {} {}", s.id(), screen.getClass().getName());
            x.then(exercise(screen, open, s));
        }));
        script.add(step("tidy", 2, x -> close()));
        return script;
    }

    /** A right click of the real player, as the client does it. */
    private void open(Subject s, int entity) {
        Minecraft mc = Minecraft.getInstance();
        BlockPos at = new BlockPos(SCREEN_X + 2, SCREEN_Y, SCREEN_Z);
        switch (s.kind()) {
            case BLOCK -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at).add(-0.5, 0, 0), Direction.WEST, at, false));
            case ENTITY -> {
                Entity e = mc.level.getEntity(entity);
                if (e == null) return;
                mc.gameMode.interactAt(mc.player, e, new EntityHitResult(e), InteractionHand.MAIN_HAND);
                mc.gameMode.interact(mc.player, e, InteractionHand.MAIN_HAND);
            }
            default -> {
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                if (mc.screen == null) {
                    mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                            new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, 0.5, 0), Direction.UP, at.below(), false));
                }
            }
        }
    }

    /** Draws a screen for a while, hovers its slots, clicks its widgets one by one and types. */
    private List<Step> exercise(Screen screen, Consumer<Script> open, Subject s) {
        List<Step> steps = new ArrayList<>();
        steps.add(step("draw", 10, x -> {}));
        steps.add(step("look at the window", 1, x -> looks("window-texture", s.mod(), s.id())));
        if (screen instanceof net.minecraft.client.gui.screens.ConfirmLinkScreen) return steps;
        if (screen instanceof AbstractContainerScreen<?> container) {
            container.getMenu().slots.stream().limit(MOST_SLOTS).forEach(slot -> steps.add(step("hover a slot", 1,
                    x -> mouseTo(container.getGuiLeft() + slot.x + 8, container.getGuiTop() + slot.y + 8))));
        }
        steps.add(step("type", 2, x -> type()));
        steps.add(step("click", 0, x -> {
            List<int[]> points = new ArrayList<>();
            Screen now = Minecraft.getInstance().screen;
            if (now != null) widgets(now.children(), points);
            // what a screen draws itself and takes clicks on is no widget: a few points of the window too
            if (now instanceof AbstractContainerScreen<?> c) {
                for (int i = 1; i <= 3; i++) for (int j = 1; j <= 3; j++) {
                    points.add(new int[] {c.getGuiLeft() + c.getXSize() * i / 4, c.getGuiTop() + c.getYSize() * j / 8});
                }
            }
            List<Step> clicks = new ArrayList<>();
            for (int i = 0; i < Math.min(points.size(), MOST_CLICKS); i++) clicks.add(click(screen.getClass(), points.get(i), open));
            x.then(clicks);
        }));
        return steps;
    }

    private Step click(Class<?> of, int[] point, Consumer<Script> open) {
        return step("click at " + point[0] + "," + point[1], 3, x -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen == null || mc.screen.getClass() != of) {
                // an earlier click closed it or opened another: that one is drawn and typed into, then the screen is opened again
                if (reopens++ >= MOST_REOPENS) return;
                List<Step> again = new ArrayList<>();
                if (mc.screen != null && screens.add(mc.screen.getClass().getName())) {
                    Drive.LOG.info("DRIVE screen {} {}", x.subject.id(), mc.screen.getClass().getName());
                    again.add(step("draw", 10, y -> {}));
                    again.add(step("type", 2, y -> type()));
                }
                again.add(step("close", 3, y -> close()));
                again.add(step("open again", 10, open));
                again.add(click(of, point, open));
                x.then(again);
                return;
            }
            mouseTo(point[0], point[1]);
            press(true);
            press(false);
        });
    }

    private static void widgets(List<? extends GuiEventListener> children, List<int[]> out) {
        for (GuiEventListener child : children) {
            if (child instanceof AbstractWidget w) {
                if (w.visible && w.active && !LEAVES_THE_GAME.matcher(w.getMessage().getString()).find()) {
                    out.add(new int[] {w.getX() + w.getWidth() / 2, w.getY() + w.getHeight() / 2});
                }
            } else if (child instanceof ContainerEventHandler inner) {
                widgets(inner.children(), out);
            }
        }
    }

    private static void close() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof AbstractContainerScreen<?>) mc.player.closeContainer();
        else if (mc.screen != null) mc.screen.onClose();
        if (mc.screen != null) mc.setScreen(null);
    }

    // ---- mouse and keyboard, through the game's handlers ----

    private static void handler(Class<?> owner, Object on, String name, Class<?>[] types, Object... args) {
        try {
            Method m = owner.getDeclaredMethod(name, types);
            m.setAccessible(true);
            m.invoke(on, args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw new IllegalStateException(name + " threw", e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(name, e);
        }
    }

    private static void mouseTo(int x, int y) {
        Minecraft mc = Minecraft.getInstance();
        var window = mc.getWindow();
        double px = (double) x * window.getScreenWidth() / window.getGuiScaledWidth();
        double py = (double) y * window.getScreenHeight() / window.getGuiScaledHeight();
        handler(MouseHandler.class, mc.mouseHandler, "onMove", new Class<?>[] {long.class, double.class, double.class}, window.getWindow(), px, py);
    }

    private static void press(boolean down) {
        Minecraft mc = Minecraft.getInstance();
        handler(MouseHandler.class, mc.mouseHandler, "onPress", new Class<?>[] {long.class, int.class, int.class, int.class},
                mc.getWindow().getWindow(), 0, down ? InputConstants.PRESS : InputConstants.RELEASE, 0);
    }

    private static void type() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) return;
        long window = mc.getWindow().getWindow();
        mc.keyboardHandler.keyPress(window, InputConstants.KEY_A, 0, InputConstants.PRESS, 0);
        handler(net.minecraft.client.KeyboardHandler.class, mc.keyboardHandler, "charTyped", new Class<?>[] {long.class, int.class, int.class},
                window, (int) 'a', 0);
        mc.keyboardHandler.keyPress(window, InputConstants.KEY_A, 0, InputConstants.RELEASE, 0);
    }

    private String end(Minecraft mc) {
        close();
        server.execute(() -> {
            setUp();
            ServerPlayer p = player();
            p.setGameMode(homeMode);
            p.teleportTo(server.overworld(), home.x, home.y, home.z, 0, 0);
        });
        Gaps.Result after = GapEvents.result();
        List<String> out = new ArrayList<>();
        renderers(mods.iterator().next(), "unknown");
        out.add("DRIVE CLIENT DONE " + mod + ": " + screens.size() + " screens, " + (plan.left() + batches.size() - batch) + " not reached, "
                + report.failureCount() + " different failures, " + engine.ticks() + " ticks");
        out.addAll(report.failureLines());
        out.addAll(report.setAsideLines());
        out.addAll(report.noEffectLines());
        out.addAll(plan.notReached());
        out.addAll(DriveReport.tried(new java.util.TreeMap<>(Gaps.markedPerMod()), before, after));
        out.forEach(l -> Drive.LOG.info("{}", l));
        List<String> gaps = Gaps.report(after, mods.size() == 1 ? mod : null);
        gaps.stream().filter(l -> !l.isEmpty()).limit(200).forEach(l -> Drive.LOG.info("DRIVE GAPS {}", l));
        try {
            // behind the server part's report, when that ran
            Path file = FMLPaths.GAMEDIR.get().resolve("logs").resolve(Drive.FILE);
            Files.createDirectories(file.getParent());
            List<String> all = new ArrayList<>();
            all.add("DRIVE CLIENT START " + mod);
            all.addAll(out);
            all.add("");
            all.addAll(gaps);
            Files.write(file, all, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (java.io.IOException e) {
            Drive.LOG.warn("could not write {}: {}", Drive.FILE, e.toString());
        }
        return "drive done: " + screens.size() + " screens, " + report.failureCount() + " screen failures";
    }
}
