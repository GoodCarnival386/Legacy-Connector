package legacyconnector.v1_12_2.net.minecraftforge.fml.common;

import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.EventBus;
import legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

public class FMLCommonHandler {
    private static final FMLCommonHandler INSTANCE = new FMLCommonHandler();
    private static final ThreadLocal<Side> MCC_EFFECTIVE_SIDE = new ThreadLocal<>();

    public static FMLCommonHandler instance() {
        return INSTANCE;
    }

    /** 1.12.2 merged the FML bus into Forge's. */
    public EventBus bus() {
        return MinecraftForge.EVENT_BUS;
    }

    public Side getSide() {
        return FMLEnvironment.dist.isClient() ? Side.CLIENT : Side.SERVER;
    }

    public Side getEffectiveSide() {
        Side contextual = MCC_EFFECTIVE_SIDE.get();
        if (contextual != null) return contextual;
        Thread t = Thread.currentThread();
        String name = t.getName();
        if (name.equals("Server thread") || name.startsWith("Netty Server IO") || name.startsWith("Netty Epoll Server IO")) return Side.SERVER;
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && server.isSameThread()) return Side.SERVER;
        // world generation on a generation worker is the server's work (1.7.10/1.12.2 generated on the server thread)
        if (org.kylebeep.legacyconnector.core.ServerWork.serverSide()) return Side.SERVER;
        return getSide();
    }

    /** Scope a synthetic entity callback to the entity's logical side; retain nested context. */
    public static Side mcc$enterEffectiveSide(Side side) {
        Side previous = MCC_EFFECTIVE_SIDE.get();
        if (side != null) MCC_EFFECTIVE_SIDE.set(side);
        return previous;
    }

    public static void mcc$restoreEffectiveSide(Side previous) {
        if (previous == null) MCC_EFFECTIVE_SIDE.remove();
        else MCC_EFFECTIVE_SIDE.set(previous);
    }

    /** Becomes a section of the modern crash report's system details. */
    public void registerCrashCallable(ICrashCallable callable) {
        if (callable == null) return;
        String label;
        try {
            label = callable.getLabel();
        } catch (RuntimeException | LinkageError e) {
            label = callable.getClass().getName();
        }
        net.neoforged.fml.CrashReportCallables.registerCrashCallable(label == null ? callable.getClass().getName() : label, () -> {
            try {
                return callable.call();
            } catch (Throwable t) {
                return "~~ERROR~~ " + t;
            }
        });
    }

    public String getModName() {
        return "fml,forge,legacyconnector";
    }

    public legacyconnector.v1_12_2.net.minecraftforge.common.util.CompoundDataFixer getDataFixer() {
        return legacyconnector.v1_12_2.net.minecraftforge.common.util.CompoundDataFixer.INSTANCE;
    }

    /** The container of a mod given by its id or by its mod instance. */
    public ModContainer findContainerFor(Object mod) {
        var all = Loader.mcc$mods();
        if (mod instanceof String id) return all.get(id);
        for (ModContainer c : all.values()) {
            if (c.getMod() == mod) return c;
        }
        return null;
    }

    /** The client's connection to its server; null on a dedicated server and while not connected. */
    public legacyconnector.v1_12_2.net.minecraft.network.NetworkManager getClientToServerNetworkManager() {
        return FMLEnvironment.dist.isClient() ? ClientConnection.get() : null;
    }

    /** Only loaded on the client. */
    private static final class ClientConnection {
        static legacyconnector.v1_12_2.net.minecraft.network.NetworkManager get() {
            return legacyconnector.v1_12_2.net.minecraftforge.fml.client.FMLClientHandler.instance().getClientToServerNetworkManager();
        }
    }

    /**
     * Null on a client that runs no server, as in 1.12 (FMLClientHandler answered the integrated server, made when a world opens): while it loads, in its
     * menus and on another machine's server, which mods tell apart by this.
     */
    public legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer getMinecraftServerInstance() {
        if (FMLEnvironment.dist != null && FMLEnvironment.dist.isClient() && net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer() == null) return null;
        return legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer.mcc$instance();
    }

    /** FML's per-side handler; its server is the one the shim wraps (the modern server once it runs, the game directory before). */
    public IFMLSidedHandler getSidedDelegate() {
        return SIDED;
    }

    private static final IFMLSidedHandler SIDED = new IFMLSidedHandler() {
        @Override
        public legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer getServer() {
            return INSTANCE.getMinecraftServerInstance();
        }

        @Override
        public void processWindowMessages() {
            if (FMLEnvironment.dist.isClient()) ClientThread.pumpWindow();
        }

        @Override
        public String stripSpecialChars(String message) {
            return FMLEnvironment.dist.isClient() ? FontChars.strip(message) : message;
        }
    };

    /** For a mod that waits on the client's thread: keeps the window from being taken for a hung program. */
    public void processWindowMessages() {
        IFMLSidedHandler side = getSidedDelegate();
        if (side != null) side.processWindowMessages();
    }

    /** The thread a message handler hands its work to: the server's for a player's connection, else the client's. */
    public legacyconnector.v1_12_2.net.minecraft.util.IThreadListener getWorldThread(legacyconnector.v1_12_2.net.minecraft.network.INetHandler net) {
        if (net instanceof legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayServer || !FMLEnvironment.dist.isClient()) {
            return getMinecraftServerInstance();
        }
        return ClientThread.get();
    }

    /** Only loaded on the client. */
    private static final class ClientThread {
        static legacyconnector.v1_12_2.net.minecraft.util.IThreadListener get() {
            return legacyconnector.v1_12_2.net.minecraft.util.IThreadListener.mcc$of(net.minecraft.client.Minecraft.getInstance());
        }

        /** As FML: on Windows only (it marks a window that does not answer as hung). GLFW allows it on the window's own thread only. */
        static void pumpWindow() {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc != null && mc.isSameThread() && net.minecraft.Util.getPlatform() == net.minecraft.Util.OS.WINDOWS) org.lwjgl.glfw.GLFW.glfwPollEvents();
        }
    }

    /** Posts that the other end of a connection named channels ({@code side}: the end this happens on). */
    public void fireNetRegistrationEvent(legacyconnector.v1_12_2.net.minecraft.network.NetworkManager manager, java.util.Set<String> channels, String operation,
            legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side side) {
        bus().post(side == legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side.CLIENT ? ClientRegistration.event(manager, channels, operation, side)
                : new legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.FMLNetworkEvent.CustomPacketRegistrationEvent<>(manager, channels, operation, side,
                        legacyconnector.v1_12_2.net.minecraft.network.NetHandlerPlayServer.class));
    }

    /** Only loaded on the client. */
    private static final class ClientRegistration {
        static legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event event(legacyconnector.v1_12_2.net.minecraft.network.NetworkManager manager,
                java.util.Set<String> channels, String operation, legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side side) {
            return new legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.FMLNetworkEvent.CustomPacketRegistrationEvent<>(manager, channels, operation, side,
                    legacyconnector.v1_12_2.net.minecraft.client.network.NetHandlerPlayClient.class);
        }
    }

    public void firePlayerChangedDimensionEvent(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, int fromDim, int toDim) {
        bus().post(new legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent(player, fromDim, toDim));
    }

    public void firePlayerCraftingEvent(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
            legacyconnector.v1_12_2.net.minecraft.item.ItemStack crafted, legacyconnector.v1_12_2.net.minecraft.inventory.IInventory craftMatrix) {
        bus().post(new legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.PlayerEvent.ItemCraftedEvent(player, crafted, craftMatrix));
    }

    public void firePlayerSmeltedEvent(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
            legacyconnector.v1_12_2.net.minecraft.item.ItemStack smelted) {
        bus().post(new legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.PlayerEvent.ItemSmeltedEvent(player, smelted));
    }

    public void firePlayerLoggedIn(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) {
        bus().post(new legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent(player));
    }

    public void firePlayerLoggedOut(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) {
        bus().post(new legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent(player));
    }

    public void firePlayerRespawnEvent(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, boolean endConquered) {
        bus().post(new legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent(player, endConquered));
    }

    /** The server {@link #expectServerStopped} was called for. */
    private volatile java.lang.ref.WeakReference<net.minecraft.server.MinecraftServer> mcc$stopping = new java.lang.ref.WeakReference<>(null);

    /** Up to 1.12.1: the running server is about to stop, {@link #handleExit} then waits for it to save. */
    public void expectServerStopped() {
        mcc$stopping = new java.lang.ref.WeakReference<>(ServerLifecycleHooks.getCurrentServer());
    }

    /** Waits for the server that was said to stop, ten seconds at most; false when there is none to wait for (or this is its own thread). */
    private boolean mcc$awaitServer() {
        var server = mcc$stopping.get();
        if (server == null || server != ServerLifecycleHooks.getCurrentServer() || server.isSameThread()) return false;
        FMLLog.info("Waiting for the server to terminate/save.");
        long end = System.nanoTime() + 10_000_000_000L;
        try {
            while (server == ServerLifecycleHooks.getCurrentServer()) {
                if (System.nanoTime() > end) {
                    FMLLog.warning("The server didn't stop within 10 seconds, exiting anyway.");
                    return true;
                }
                Thread.sleep(50L);
            }
            FMLLog.info("Server terminated.");
        } catch (InterruptedException e) {
            FMLLog.warning("Interrupted wait, exiting.");
        }
        return true;
    }

    /** Forge's exit with a code (the soft exit of {@link #exitJava}). */
    public void handleExit(int retVal) {
        if (mcc$awaitServer()) System.exit(retVal);
        exitJava(retVal, false);
    }

    /** A mod asking the game to quit: the modern server or client is told to stop instead of the JVM being halted under it. */
    public void exitJava(int exitCode, boolean hardExit) {
        org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.12.2").warn("A 1.12.2 mod asked the game to exit with code {}", exitCode, new Throwable("exit request"));
        if (hardExit) Runtime.getRuntime().halt(exitCode);
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) server.halt(false);
        else System.exit(exitCode);
    }

    // FML's fields: mods that change the title screen's lines compute them, then read or replace both lists by reflection
    private java.util.List<String> brandings;
    private java.util.List<String> brandingsNoMC;

    /** Makes the version lines once; later calls keep them. */
    public void computeBranding() {
        if (brandings != null) return;
        Loader loader = Loader.instance();
        int mods = loader.getModList().size(), active = loader.getActiveModList().size();
        java.util.List<String> lines = java.util.List.of(loader.getMCVersionString(), loader.getMCPVersionString(), "Powered by Forge 14.23.5.2860 (Legacy Connector)",
                String.format("%d mod%s loaded, %d mod%s active", mods, mods != 1 ? "s" : "", active, active != 1 ? "s" : ""));
        brandingsNoMC = lines.subList(1, lines.size());
        brandings = lines;
    }

    /** The version lines of the title screen and crash reports, with or without Minecraft's own. */
    public java.util.List<String> getBrandings(boolean includeMC) {
        if (brandings == null) computeBranding();
        return com.google.common.collect.ImmutableList.copyOf(includeMC ? brandings : brandingsNoMC);
    }

    public org.apache.logging.log4j.Logger getFMLLogger() {
        return FMLLog.log;
    }

    /** The directory that holds the running world's folder (mods append {@code getFolderName()}): saves/ on a client, the game directory on a server. */
    public java.io.File getSavesDirectory() {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            var parent = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize().getParent();
            if (parent != null) return parent.toFile();
        }
        return net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().resolve("saves").toFile();
    }

    public void raiseException(Throwable exception, String message, boolean stopGame) {
        org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.12.2").error("Something raised an exception. The message was '{}'. 'stopGame' is {}", message, stopGame,
                exception);
        if (stopGame) throw new RuntimeException(message, exception);
    }

    // ---- area F

    public void firePlayerItemPickupEvent(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
            legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem item, legacyconnector.v1_12_2.net.minecraft.item.ItemStack clone) {
        bus().post(new legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.PlayerEvent.ItemPickupEvent(player, item, clone));
    }

    /** The form up to 1.11, without the stack as it was before the pickup. */
    public void firePlayerItemPickupEvent(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
            legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem item) {
        firePlayerItemPickupEvent(player, item, item.getItem());
    }

    /** The client's language code (en_us on a server). */
    public String getCurrentLanguage() {
        if (!net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) return "en_us";
        return ClientLanguage.get();
    }

    /** Opens a legacy screen on the client (FML's own screens and mods' ones). */
    public void showGuiScreen(Object clientGuiScreen) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) ClientLanguage.show(clientGuiScreen);
    }

    /** The modern level saves its own data; FML's save hooks have nothing to add. */
    public void handleWorldDataSave(legacyconnector.v1_12_2.net.minecraft.world.storage.SaveHandler handler, legacyconnector.v1_12_2.net.minecraft.world.storage.WorldInfo worldInfo,
            legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tagCompound) {
    }

    public boolean isDisplayCloseRequested() {
        return false;
    }

    public void onRenderTickStart(float timer) {
        bus().post(new legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.TickEvent.RenderTickEvent(
                legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.TickEvent.Phase.START, timer));
    }

    public void onRenderTickEnd(float timer) {
        bus().post(new legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.TickEvent.RenderTickEvent(
                legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END, timer));
    }

    /** The client's search trees are rebuilt by the modern creative screen itself. */
    public void reloadSearchTrees() {
    }

    /** Only loaded on the client. */
    private static final class ClientLanguage {
        static String get() {
            return net.minecraft.client.Minecraft.getInstance().getLanguageManager().getSelected();
        }

        static void show(Object screen) {
            // single player: a block's onBlockActivated also runs on the server thread, where FML's side is still CLIENT; screens belong to the render thread
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (!mc.isSameThread()) {
                mc.execute(() -> show(screen));
                return;
            }
            if (screen == null) {
                net.minecraft.client.Minecraft.getInstance().setScreen(null);
            } else if (screen instanceof legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreen legacy) {
                org.kylebeep.legacyconnector.v1_12_2.client.ClientGui1122.display(legacy);
            } else if (screen instanceof net.minecraft.client.gui.screens.Screen modern) {
                net.minecraft.client.Minecraft.getInstance().setScreen(modern);
            }
        }
    }

    /** A chat or log line for this side: a client drops the formatting codes and the characters its font does not have, a server keeps the text. */
    public String stripSpecialChars(String message) {
        IFMLSidedHandler side = getSidedDelegate();
        return side == null ? message : side.stripSpecialChars(message);
    }

    /** The characters FML's client handler let through. */
    private static final class FontChars {
        private static final com.google.common.base.CharMatcher OTHERS = com.google.common.base.CharMatcher.anyOf(
                "\u00c0\u00c1\u00c2\u00c8\u00ca\u00cb\u00cd\u00d3\u00d4\u00d5\u00da\u00df\u00e3\u00f5\u011f\u0130\u0131\u0152\u0153\u015e"
                    + "\u015f\u0174\u0175\u017e\u0207\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'"
                    + "()*+,-./0123456789:;"
                    + "<=>?@ABCDEFGHIJKLMNO"
                    + "PQRSTUVWXYZ[\\]^_`abc"
                    + "defghijklmnopqrstuvw"
                    + "xyz{|}~\u0000\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00ea\u00eb\u00e8\u00ef"
                    + "\u00ee\u00ec\u00c4\u00c5\u00c9\u00e6\u00c6\u00f4\u00f6\u00f2\u00fb\u00f9\u00ff\u00d6\u00dc\u00f8\u00a3\u00d8\u00d7\u0192"
                    + "\u00e1\u00ed\u00f3\u00fa\u00f1\u00d1\u00aa\u00ba\u00bf\u00ae\u00ac\u00bd\u00bc\u00a1\u00ab\u00bb\u2591\u2592\u2593\u2502"
                    + "\u2524\u2561\u2562\u2556\u2555\u2563\u2551\u2557\u255d\u255c\u255b\u2510\u2514\u2534\u252c\u251c\u2500\u253c\u255e\u255f"
                    + "\u255a\u2554\u2569\u2566\u2560\u2550\u256c\u2567\u2568\u2564\u2565\u2559\u2558\u2552\u2553\u256b\u256a\u2518\u250c\u2588"
                    + "\u2584\u258c\u2590\u2580\u03b1\u03b2\u0393\u03c0\u03a3\u03c3\u03bc\u03c4\u03a6\u0398\u03a9\u03b4\u221e\u2205\u2208\u2229"
                    + "\u2261\u00b1\u2265\u2264\u2320\u2321\u00f7\u2248\u00b0\u2219\u00b7\u221a\u207f\u00b2\u25a0\u0000").negate();

        static String strip(String message) {
            return OTHERS.removeFrom(legacyconnector.v1_12_2.net.minecraft.util.StringUtils.stripControlCodes(message));
        }
    }

    /** Runs the task here and logs what it threw, as Forge did (GeckoLib 3 sets its client side up through it). */
    public static void callFuture(java.util.concurrent.FutureTask<?> task) {
        try {
            task.run();
            task.get(); // throws what the task threw
        } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
            FMLLog.log.fatal("Exception caught executing FutureTask: {}", e.toString(), e);
        }
    }
}
