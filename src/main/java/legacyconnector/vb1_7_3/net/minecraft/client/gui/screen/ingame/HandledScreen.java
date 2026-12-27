package legacyconnector.vb1_7_3.net.minecraft.client.gui.screen.ingame;

import legacyconnector.vb1_7_3.net.minecraft.client.gui.screen.Screen;
import legacyconnector.vb1_7_3.net.minecraft.screen.ScreenHandler;
import org.kylebeep.legacyconnector.vb1_7_3.GuiDrawB173;

/**
 * Beta 1.7.3 {@code GuiContainer}. Its container is hosted by a modern menu ({@code LegacyB173Menu}) and the modern container screen draws
 * the slots, their items, the carried stack and tooltips and handles the clicks; this class draws what the mod draws: the background
 * ({@link #drawBackground}), the foreground relative to the GUI's corner ({@link #drawForeground}) and buttons.
 */
public abstract class HandledScreen extends Screen {
    protected int backgroundWidth = 176;
    protected int backgroundHeight = 166;
    public ScreenHandler container;

    public HandledScreen(ScreenHandler container) {
        this.container = container;
    }

    @Override
    public void init() {
        super.init();
    }

    /**
     * Set when a frame reached this class's {@code drawScreen}, which is where Beta drew the hovered slot's name. A screen that replaces
     * {@code drawScreen} (a trader drawing its own price box) never showed it, so the native screen then draws no slot tooltip.
     */
    public boolean mcc$drewSlots;

    /** MCP {@code drawScreen} without the slots (the modern screen draws those over it). */
    @Override
    public void render(int mouseX, int mouseY, float delta) {
        mcc$drewSlots = true;
        renderBackground();
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        drawBackground(delta);
        GuiDrawB173.slotsNext();
        GuiDrawB173.push();
        GuiDrawB173.translate(x, y, 0);
        try {
            drawForeground();
        } finally {
            GuiDrawB173.pop();
        }
        super.render(mouseX, mouseY, delta);
    }

    /** MCP {@code drawGuiContainerForegroundLayer}: drawn relative to the GUI's top left corner. */
    protected void drawForeground() {}

    /** MCP {@code drawGuiContainerBackgroundLayer}: drawn in screen coordinates. */
    protected abstract void drawBackground(float delta);

    private boolean mcc$reachedSlots;

    /** Beta's {@code GuiContainer.mouseClicked} clicked the slot under the mouse: a screen that does not call it (a locked chest) clicks none. */
    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        mcc$reachedSlots = true;
        super.mouseClicked(mouseX, mouseY, button);
    }

    /** Runs the screen's own click; true when it reached {@link #mouseClicked} of this class, which is where Beta clicked slots. */
    public boolean mcc$clickReachesSlots(int mouseX, int mouseY, int button) {
        mcc$reachedSlots = false;
        mcc$mouseClicked(mouseX, mouseY, button);
        return mcc$reachedSlots;
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int button) {
        super.mouseReleased(mouseX, mouseY, button);
    }

    /** Escape and the inventory key close the modern screen itself. */
    @Override
    protected void keyPressed(char character, int keyCode) {}

    @Override
    public void removed() {}

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
    }

    /** MCP {@code getSlotAtPosition}: the slot under a position of the screen, or null. Mods that show what the mouse is on call it by reflection. */
    private legacyconnector.vb1_7_3.net.minecraft.screen.slot.Slot getSlotAt(int x, int y) {
        if (container == null) return null;
        for (Object o : container.slots) {
            var slot = (legacyconnector.vb1_7_3.net.minecraft.screen.slot.Slot) o;
            if (isPointOverSlot(slot, x, y)) return slot;
        }
        return null;
    }

    /** MCP {@code getIsMouseOverSlot}. */
    private boolean isPointOverSlot(legacyconnector.vb1_7_3.net.minecraft.screen.slot.Slot slot, int x, int y) {
        x -= (width - backgroundWidth) / 2;
        y -= (height - backgroundHeight) / 2;
        return x >= slot.x - 1 && x < slot.x + 17 && y >= slot.y - 1 && y < slot.y + 17;
    }

    /** The size of the native window this screen stands for. */
    public void mcc$panel(int width, int height) {
        backgroundWidth = width;
        backgroundHeight = height;
    }

    public int mcc$backgroundWidth() {
        return backgroundWidth;
    }

    public int mcc$backgroundHeight() {
        return backgroundHeight;
    }
}
