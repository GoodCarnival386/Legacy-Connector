package legacyconnector.v1_7_10.net.minecraft.client.gui;

import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.kylebeep.legacyconnector.v1_12_2.client.Fields1122;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/**
 * The in-game HUD ({@code Minecraft.ingameGUI}); mods mostly reach the chat window through it. The HUD itself is the
 * modern one; mods that subclass this to draw their own overlays (Witchery) get the hotbar slot helper below.
 */
public class GuiIngame extends Gui {
    private final GuiNewChat persistantChatGUI = new GuiNewChat();
    protected final Minecraft mc;
    protected final java.util.Random rand = new java.util.Random();

    public GuiIngame() {
        this(Minecraft.getMinecraft());
    }

    public GuiIngame(Minecraft mc) {
        this.mc = mc;
    }

    private GuiStreamIndicator streamIndicator;

    private GuiStreamIndicator mcc$stream() {
        if (streamIndicator == null) streamIndicator = new GuiStreamIndicator(mc);
        return streamIndicator;
    }

    /** Draws the signs of a running broadcast (its viewers, paused, microphone) with their right edge 10 left of {@code width}. */
    public void renderStreamIndicator(float width, float height) {
        mcc$stream().render((int) (width - 10.0F), 10);
    }

    private static boolean mcc$drawingAll;

    /**
     * Draws the whole HUD where the caller draws: the game's own, with its layers (a mod's picture of the game's screen, a HUD subclass that calls its
     * parent). The overlay events of the frame are the game's own drawing's; a mod that calls this from one of them gets nothing drawn twice.
     */
    public void renderGameOverlay(float partialTicks, boolean hasScreen, int mouseX, int mouseY) {
        var modern = net.minecraft.client.Minecraft.getInstance();
        if (mcc$drawingAll || modern.level == null || modern.player == null || !modern.isSameThread()) return;
        var graphics = RenderContext.gui();
        boolean own = graphics == null;
        if (own) graphics = new net.minecraft.client.gui.GuiGraphics(modern, modern.renderBuffers().bufferSource());
        mcc$drawingAll = true;
        try {
            modern.gui.render(graphics, modern.getTimer());
            if (own) graphics.flush();
        } finally {
            mcc$drawingAll = false;
        }
    }

    /**
     * One tick of the HUD. Its counters (action bar, held item's name, age) are the modern HUD's own, which the game ticks once; here only the broadcast
     * sign pulses, or a mod ticking a HUD of its own would run the game's messages out twice as fast.
     */
    public void updateTick() {
        mcc$stream().func_152439_a();
    }

    public GuiNewChat getChatGUI() {
        return persistantChatGUI;
    }

    public int getUpdateCounter() {
        return net.minecraft.client.Minecraft.getInstance().gui.getGuiTicks();
    }

    public void setRecordPlayingMessage(String message) {
        setRecordPlaying(legacyconnector.v1_7_10.net.minecraft.client.resources.I18n.format("record.nowPlaying", message), true);
    }

    /** The action-bar message above the hotbar; {@code isPlaying} cycles its colours as a playing record did. */
    public void setRecordPlaying(String message, boolean isPlaying) {
        net.minecraft.client.Minecraft.getInstance().gui.setOverlayMessage(net.minecraft.network.chat.Component.literal(message), isPlaying);
    }

    /** Draws hotbar slot {@code slot}'s item at (x, y) with its count and damage bar, bobbing while it was just picked up. */
    protected void renderInventorySlot(int slot, int x, int y, float partialTicks) {
        var gui = RenderContext.gui();
        var player = org.kylebeep.legacyconnector.v1_7_10.client.ClientPlayers.local();
        if (gui == null || player == null) return;
        var stack = player.getInventory().getItem(slot);
        if (stack.isEmpty()) return;
        float pop = stack.getPopTime() - partialTicks;
        if (pop > 0.0F) {
            float s = 1.0F + pop / 5.0F;
            gui.pose().pushPose();
            gui.pose().translate(x + 8, y + 12, 0.0F);
            gui.pose().scale(1.0F / s, (s + 1.0F) / 2.0F, 1.0F);
            gui.pose().translate(-(x + 8), -(y + 12), 0.0F);
        }
        gui.renderItem(player, stack, x, y, slot);
        if (pop > 0.0F) gui.pose().popPose();
        gui.renderItemDecorations(net.minecraft.client.Minecraft.getInstance().font, stack, x, y);
    }

    // The rest of the old HUD's fields that mods read or write by reflection, on the modern HUD (phantoms). Without the first one a mod that
    // hides its held item's name failed in every frame.

    /** Phantom: ticks the held item's name stays shown above the hotbar. */
    @Deprecated
    protected int remainingHighlightTicks;
    /** Phantom: the stack whose name is shown. */
    @Deprecated
    protected ItemStack highlightingItemStack;
    /** Phantom: HUD ticks since the world was joined. */
    @Deprecated
    protected int updateCounter;
    /** Phantom: the action bar text. */
    @Deprecated
    protected String recordPlaying;
    /** Phantom: ticks the action bar text stays. */
    @Deprecated
    protected int recordPlayingUpFor;
    /** Phantom: whether that text cycles its colours. */
    @Deprecated
    protected boolean recordIsPlaying;

    /** Phantom: the vignette's eased brightness (the modern HUD's). */
    @Deprecated
    public float prevVignetteBrightness;

    public static float mcc$get$prevVignetteBrightness(GuiIngame g) {
        return net.minecraft.client.Minecraft.getInstance().gui.vignetteBrightness;
    }

    public static void mcc$set$prevVignetteBrightness(GuiIngame g, float value) {
        net.minecraft.client.Minecraft.getInstance().gui.vignetteBrightness = value;
    }

    private static Object hudField(String name) {
        return Fields1122.get(net.minecraft.client.gui.Gui.class, net.minecraft.client.Minecraft.getInstance().gui, name);
    }

    private static void hudField(String name, Object value) {
        Fields1122.set(net.minecraft.client.gui.Gui.class, net.minecraft.client.Minecraft.getInstance().gui, name, value);
    }

    public static int mcc$get$remainingHighlightTicks(GuiIngame g) {
        return hudField("toolHighlightTimer") instanceof Integer n ? n : 0;
    }

    public static void mcc$set$remainingHighlightTicks(GuiIngame g, int value) {
        hudField("toolHighlightTimer", value);
    }

    public static ItemStack mcc$get$highlightingItemStack(GuiIngame g) {
        return hudField("lastToolHighlight") instanceof net.minecraft.world.item.ItemStack s && !s.isEmpty() ? ItemStack.mcc$wrap(s) : null;
    }

    public static void mcc$set$highlightingItemStack(GuiIngame g, ItemStack stack) {
        hudField("lastToolHighlight", stack == null ? net.minecraft.world.item.ItemStack.EMPTY : ItemStack.mcc$toModern(stack));
    }

    public static int mcc$get$updateCounter(GuiIngame g) {
        return net.minecraft.client.Minecraft.getInstance().gui.getGuiTicks();
    }

    public static void mcc$set$updateCounter(GuiIngame g, int value) {
        hudField("tickCount", value);
    }

    public static String mcc$get$recordPlaying(GuiIngame g) {
        return hudField("overlayMessageString") instanceof net.minecraft.network.chat.Component c ? c.getString() : "";
    }

    public static void mcc$set$recordPlaying(GuiIngame g, String message) {
        hudField("overlayMessageString", message == null ? null : net.minecraft.network.chat.Component.literal(message));
    }

    public static int mcc$get$recordPlayingUpFor(GuiIngame g) {
        return hudField("overlayMessageTime") instanceof Integer n ? n : 0;
    }

    public static void mcc$set$recordPlayingUpFor(GuiIngame g, int value) {
        hudField("overlayMessageTime", value);
    }

    public static boolean mcc$get$recordIsPlaying(GuiIngame g) {
        return hudField("animateOverlayMessageColor") instanceof Boolean b && b;
    }

    public static void mcc$set$recordIsPlaying(GuiIngame g, boolean value) {
        hudField("animateOverlayMessageColor", value);
    }

    // Members125 batch 1

    /** 1.2.5 {@code GuiIngame.clearChat()}: removes every chat line. */
    public void mcc125$clearChat() {
        getChatGUI().clearChatMessages();
    }

    /** Phantom: the item renderer of the HUD ({@link #mcc$get$itemRenderer}); made when it is asked for, a dedicated server loads this class too. */
    @Deprecated
    protected static legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderItem itemRenderer;

    public static legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderItem mcc$get$itemRenderer() {
        return legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderItem.getInstance();
    }
}
