package legacyconnector.v1_7_10.net.minecraft.client.gui;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.client.resources.ResourcePackListEntry;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;

/** One of the two lists of the resource packs screen, under its heading. It shows the list it was given, live. */
public abstract class GuiResourcePackList extends GuiListExtended {
    protected final Minecraft mc;
    protected final List field_148204_l;

    public GuiResourcePackList(Minecraft mc, int width, int height, List entries) {
        super(mc, width, height, 32, height - 55 + 4, 36);
        this.mc = mc;
        this.field_148204_l = entries;
        this.field_148163_i = false;
        setHasListHeader(true, (int) (mc.fontRenderer.FONT_HEIGHT * 1.5F));
    }

    @Override
    protected void drawListHeader(int x, int y, Tessellator tessellator) {
        String heading = EnumChatFormatting.UNDERLINE + "" + EnumChatFormatting.BOLD + getListHeader();
        var font = mc.fontRenderer;
        font.drawString(heading, x + width / 2 - font.getStringWidth(heading) / 2, Math.min(top + 3, y), 0xFFFFFF);
    }

    /** The heading. */
    protected abstract String getListHeader();

    public List getList() {
        return field_148204_l;
    }

    @Override
    protected int getSize() {
        return getList().size();
    }

    @Override
    public ResourcePackListEntry getListEntry(int index) {
        return (ResourcePackListEntry) getList().get(index);
    }

    @Override
    public int getListWidth() {
        return width;
    }

    @Override
    protected int getScrollBarX() {
        return right - 6;
    }
}
