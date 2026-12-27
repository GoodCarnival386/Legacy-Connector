package legacyconnector.v1_7_10.net.minecraft.client.resources;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.gui.Gui;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiListExtended;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreenResourcePacks;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * A pack in the resource packs screen's lists: its icon, name and description, and over the icon under the mouse the arrows that move it to the
 * other list, up and down. The icon's own click does what the arrow shows.
 */
public abstract class ResourcePackListEntry implements GuiListExtended.IGuiListEntry {
    private static final ResourceLocation field_148316_c = new ResourceLocation("textures/gui/resource_packs.png");
    private static final int ICON = 32;
    private static final int TEXT_WIDTH = 157;

    protected final Minecraft field_148317_a;
    protected final GuiScreenResourcePacks field_148315_b;

    public ResourcePackListEntry(GuiScreenResourcePacks gui) {
        this.field_148315_b = gui;
        this.field_148317_a = Minecraft.getMinecraft();
    }

    @Override
    public void drawEntry(int index, int x, int y, int listWidth, int slotHeight, Tessellator tessellator, int mouseX, int mouseY, boolean isSelected) {
        func_148313_c();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, ICON, ICON, 32.0F, 32.0F);
        if ((isSelected || net.minecraft.client.Minecraft.getInstance().options.touchscreen().get()) && func_148310_d()) {
            field_148317_a.getTextureManager().bindTexture(field_148316_c);
            Gui.drawRect(x, y, x + ICON, y + ICON, 0xA0909090);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            int overX = mouseX - x, overY = mouseY - y;
            if (func_148309_e()) {
                arrow(x, y, 0.0F, overX < ICON);
            } else {
                boolean rightHalf = overX < ICON && overX > 16;
                if (func_148308_f()) arrow(x, y, 32.0F, overX < 16);
                if (func_148314_g()) arrow(x, y, 96.0F, rightHalf && overY < 16);
                if (func_148307_h()) arrow(x, y, 64.0F, rightHalf && overY > 16);
            }
        }
        var font = field_148317_a.fontRenderer;
        String name = func_148312_b();
        if (font.getStringWidth(name) > TEXT_WIDTH) name = font.trimStringToWidth(name, TEXT_WIDTH - font.getStringWidth("...")) + "...";
        font.drawStringWithShadow(name, x + ICON + 2, y + 1, 0xFFFFFF);
        List lines = font.listFormattedStringToWidth(func_148311_a(), TEXT_WIDTH);
        for (int i = 0; i < 2 && i < lines.size(); i++) font.drawStringWithShadow((String) lines.get(i), x + ICON + 2, y + 12 + 10 * i, 0x808080);
    }

    private static void arrow(int x, int y, float u, boolean lit) {
        Gui.drawModalRectWithCustomSizedTexture(x, y, u, lit ? 32.0F : 0.0F, ICON, ICON, 256.0F, 256.0F);
    }

    /** The description. */
    protected abstract String func_148311_a();

    /** The name. */
    protected abstract String func_148312_b();

    /** Binds the icon. */
    protected abstract void func_148313_c();

    /** Whether the entry can be moved at all. */
    protected boolean func_148310_d() {
        return true;
    }

    /** Whether it can be chosen. */
    protected boolean func_148309_e() {
        return !field_148315_b.hasResourcePackEntry(this);
    }

    /** Whether it can be taken out of the chosen packs. */
    protected boolean func_148308_f() {
        return field_148315_b.hasResourcePackEntry(this);
    }

    /** Whether it can go up. */
    protected boolean func_148314_g() {
        List list = field_148315_b.func_146962_b(this);
        int at = list.indexOf(this);
        return at > 0 && ((ResourcePackListEntry) list.get(at - 1)).func_148310_d();
    }

    /** Whether it can go down. */
    protected boolean func_148307_h() {
        List list = field_148315_b.func_146962_b(this);
        int at = list.indexOf(this);
        return at >= 0 && at < list.size() - 1 && ((ResourcePackListEntry) list.get(at + 1)).func_148310_d();
    }

    @Override
    public boolean mousePressed(int index, int mouseX, int mouseY, int button, int relativeX, int relativeY) {
        if (!func_148310_d() || relativeX > ICON) return false;
        if (func_148309_e()) {
            field_148315_b.func_146962_b(this).remove(this);
            field_148315_b.func_146963_h().add(0, this);
            return true;
        }
        if (relativeX < 16 && func_148308_f()) {
            field_148315_b.func_146962_b(this).remove(this);
            field_148315_b.func_146964_g().add(0, this);
            return true;
        }
        if (relativeX > 16 && relativeY < 16 && func_148314_g()) return shift(-1);
        if (relativeX > 16 && relativeY > 16 && func_148307_h()) return shift(1);
        return false;
    }

    private boolean shift(int step) {
        List list = field_148315_b.func_146962_b(this);
        int at = list.indexOf(this);
        list.remove(this);
        list.add(at + step, this);
        return true;
    }

    @Override
    public void mouseReleased(int index, int mouseX, int mouseY, int button, int relativeX, int relativeY) {
    }
}
