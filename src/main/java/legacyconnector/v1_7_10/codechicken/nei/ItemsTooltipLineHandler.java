package legacyconnector.v1_7_10.codechicken.nei;

import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.lib.gui.GuiDraw;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rectangle4i;
import legacyconnector.v1_7_10.codechicken.nei.guihook.GuiContainerManager;
import legacyconnector.v1_7_10.codechicken.nei.recipe.StackInfo;
import legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** Items inside a tooltip: a heading, the first ones with their names when asked for, the others side by side, and how many did not fit. */
public class ItemsTooltipLineHandler implements GuiDraw.ITooltipLineHandler {
    protected static final int SLOT_SIZE = 18, MAX_COLUMNS = 11, NAME_X = 20;

    /** Draws an item of the tooltip. */
    public interface AmountRenderer {
        void draw(int x, int y, ItemStack stack, long amount);
    }

    public static class NoAmountRenderer implements AmountRenderer {
        @Override
        public void draw(int x, int y, ItemStack stack, long amount) {
            GuiContainerManager.mcc$drawItem(x, y, stack, "");
        }

        protected static void drawAmountText(String text, Rectangle4i rect, int color, NEIClientUtils.Alignment alignment) {
            NEIClientUtils.drawNEIOverlayText(text, rect, 1F, color, true, alignment);
        }
    }

    public static class TotalAmountRenderer extends NoAmountRenderer {
        @Override
        public void draw(int x, int y, ItemStack stack, long amount) {
            super.draw(x, y, stack, amount);
            drawAmount(new Rectangle4i(x, y, 16, 16), stack, amount);
        }

        protected void drawAmount(Rectangle4i rect, ItemStack stack, long amount) {
            String text = formatAmount(stack, amount);
            if (text.isEmpty()) return;
            drawAmountText(text, rect, 0xFFFFFF, StackInfo.isFluidDisplayItem(stack) ? NEIClientUtils.Alignment.BottomLeft : NEIClientUtils.Alignment.BottomRight);
        }

        protected String formatAmount(ItemStack stack, long amount) {
            return amount == 0 ? "" : NEIClientUtils.formatSlotAmount(amount, StackInfo.isFluidDisplayItem(stack));
        }
    }

    protected final List<ItemStack> items = new ArrayList<>();
    protected final List<Long> amounts = new ArrayList<>();
    protected final List<String> names = new ArrayList<>();
    protected AmountRenderer amountRenderer;
    protected String label;
    protected EnumChatFormatting labelColor = EnumChatFormatting.GRAY;
    protected int activeStackIndex = -1;
    protected Dimension size = new Dimension();
    protected int maxNamedRows;
    protected int length;
    protected int rows;
    protected int nameRows;
    protected int gridColumns;
    protected int gridCount;

    /** With the names of up to {@code namedRows} items beside them, as far as {@code maxRows} rows allow. */
    public static ItemsTooltipLineHandler of(String label, List<ItemStack> items, int maxRows, int namedRows) {
        return new ItemsTooltipLineHandler(label, items, true, maxRows, namedRows);
    }

    public ItemsTooltipLineHandler(String label, List<ItemStack> items) {
        this(label, items, true, 5, 0);
    }

    public ItemsTooltipLineHandler(String label, List<ItemStack> items, boolean showAmounts, int maxRows) {
        this(label, items, showAmounts, maxRows, 0);
    }

    protected ItemsTooltipLineHandler(String label, List<ItemStack> items, boolean showAmounts, int maxRows, int namedRows) {
        this.label = label;
        for (var e : ItemStackAmount.of(items).entrySet()) {
            this.items.add(StackInfo.loadFromNBT(e.getKey(), 0));
            amounts.add(Math.max(0, e.getValue()));
        }
        if (this.items.isEmpty()) {
            for (ItemStack stack : items) {
                this.items.add(stack);
                amounts.add(0L);
            }
        }
        amountRenderer = showAmounts ? new TotalAmountRenderer() : new NoAmountRenderer();
        length = this.items.size();
        maxNamedRows = namedRows;
        setMaxRows(maxRows);
    }

    protected static int headerHeight() {
        return GuiDraw.fontRenderer.FONT_HEIGHT + 4;
    }

    protected int labelWidth() {
        return GuiDraw.fontRenderer.getStringWidth(label) + 15;
    }

    public ItemsTooltipLineHandler setMaxRows(int maxRows) {
        if (length == 0) return this;
        names.clear();
        nameRows = 0;
        if (!layoutWithNames(maxRows)) layoutAsGrid(maxRows);
        size.height = rows * SLOT_SIZE + headerHeight();
        return this;
    }

    public int getRows() {
        return rows;
    }

    /** As many items with names as leave room for all the others; false when even without names not all of them fit. */
    protected boolean layoutWithNames(int maxRows) {
        int named = Math.min(maxNamedRows, length <= maxRows ? length : maxRows - 1);
        int[] widths = new int[named + 1]; // of the heading and the first n names
        widths[0] = labelWidth();
        for (int i = 0; i < named; i++) {
            String name = items.get(i).getDisplayName();
            names.add(name);
            widths[i + 1] = Math.max(widths[i], NAME_X + GuiDraw.fontRenderer.getStringWidth(name));
        }
        for (int n = named; n >= 0; n--) {
            int others = length - n, width = Math.max(widths[n], Math.min(others, MAX_COLUMNS) * SLOT_SIZE);
            int columns = Math.max(1, width / SLOT_SIZE), otherRows = (others + columns - 1) / columns;
            if (n + otherRows > maxRows) continue;
            nameRows = n;
            gridColumns = columns;
            gridCount = others;
            rows = n + otherRows;
            size.width = width;
            return true;
        }
        names.clear();
        return false;
    }

    protected void layoutAsGrid(int maxRows) {
        gridColumns = Math.min(MAX_COLUMNS, length);
        rows = Math.min(maxRows, (length + gridColumns - 1) / gridColumns);
        gridCount = Math.min(length, gridColumns * rows);
        size.width = Math.max(gridColumns * SLOT_SIZE, labelWidth());
        if (gridCount < length) gridCount -= reservedColumns(length - gridCount);
    }

    /** The slots that "+n" takes. */
    protected int reservedColumns(int more) {
        return (int) Math.ceil((GuiDraw.fontRenderer.getStringWidth("+" + more) - 2) / (float) SLOT_SIZE);
    }

    public ItemsTooltipLineHandler setAmountRenderer(AmountRenderer renderer) {
        amountRenderer = renderer;
        return this;
    }

    /** The item that is marked. */
    public void setActiveStack(ItemStack active) {
        activeStackIndex = -1;
        for (int i = 0; i < items.size() && activeStackIndex < 0; i++) if (NEIClientUtils.areStacksSameType(items.get(i), active)) activeStackIndex = i;
    }

    public ItemStack getActiveStack() {
        return activeStackIndex < 0 ? null : items.get(activeStackIndex);
    }

    public List<ItemStack> getItems() {
        return items;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    @Override
    public Dimension getSize() {
        return size;
    }

    public void setLabelColor(EnumChatFormatting color) {
        labelColor = color;
    }

    public void setLabel(String label) {
        this.label = label;
        size.width = Math.max(size.width, labelWidth());
    }

    @Override
    public void draw(int x, int y) {
        if (length == 0) return;
        FontRenderer font = GuiDraw.fontRenderer;
        font.drawStringWithShadow(labelColor + label + ":", x, y + 2, 0);
        int top = y + font.FONT_HEIGHT + 4;
        GL11.glPushMatrix();
        GL11.glTranslatef(x, top, 0);
        try {
            for (int i = 0; i < nameRows; i++) drawSlot(0, i * SLOT_SIZE, i);
            int shift = gridIndexShift();
            for (int i = 0; i < gridCount; i++) drawSlot(i % gridColumns * SLOT_SIZE, (nameRows + i / gridColumns) * SLOT_SIZE, nameRows + shift + i);
            NEIClientUtils.gl2DRenderContext(() -> drawTexts(font));
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void drawTexts(FontRenderer font) {
        int down = 1 + Math.round((16 - font.FONT_HEIGHT) / 2F);
        for (int i = 0; i < nameRows; i++) font.drawStringWithShadow(EnumChatFormatting.GRAY + names.get(i), NAME_X, i * SLOT_SIZE + down, 0xFFFFFF);
        int more = length - nameRows - gridCount;
        if (more <= 0) return;
        String text = "+" + more;
        font.drawStringWithShadow(EnumChatFormatting.GRAY + text, size.width - font.getStringWidth(text) - 2, (rows - 1) * SLOT_SIZE + down, 0xFFFFFF);
    }

    /** The items left out at the start so that the marked one is shown. */
    protected int gridIndexShift() {
        return nameRows > 0 || activeStackIndex < 0 ? 0 : Math.max(0, Math.min(length - gridCount, activeStackIndex - gridCount + 2));
    }

    protected void drawSlot(int x, int y, int index) {
        if (activeStackIndex == index) NEIClientUtils.gl2DRenderContext(() -> GuiDraw.drawRect(x, y, SLOT_SIZE, SLOT_SIZE, 0x66555555));
        drawStackWithAmount(x, y, index);
    }

    protected void drawStackWithAmount(int x, int y, int index) {
        amountRenderer.draw(x + 1, y + 1, items.get(index), amounts.get(index));
    }
}
