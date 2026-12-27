package legacyconnector.v1_7_10.net.minecraft.client.gui;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.client.settings.GameSettings;

/** 1.7.10's scrolling list of option buttons and sliders, two per row (the video settings list). */
public class GuiOptionsRowList extends GuiListExtended {
    private final List<Row> field_148184_k = new ArrayList<>();

    public GuiOptionsRowList(Minecraft mc, int width, int height, int top, int bottom, int slotHeight, GameSettings.Options... options) {
        super(mc, width, height, top, bottom, slotHeight);
        this.field_148163_i = false;
        for (int i = 0; i < options.length; i += 2) {
            GameSettings.Options second = i < options.length - 1 ? options[i + 1] : null;
            field_148184_k.add(new Row(func_148182_a(mc, width / 2 - 155, 0, options[i]), func_148182_a(mc, width / 2 - 155 + 160, 0, second)));
        }
    }

    private GuiButton func_148182_a(Minecraft mc, int x, int y, GameSettings.Options option) {
        if (option == null) return null;
        int id = option.returnEnumOrdinal();
        if (option.getEnumFloat()) return new GuiOptionSlider(id, x, y, option);
        return new GuiOptionButton(id, x, y, option, Minecraft.mcc$get$gameSettings(mc).getKeyBinding(option));
    }

    @Override
    public Row getListEntry(int index) {
        return field_148184_k.get(index);
    }

    @Override
    protected int getSize() {
        return field_148184_k.size();
    }

    @Override
    public int getListWidth() {
        return 400;
    }

    @Override
    protected int getScrollBarX() {
        return super.getScrollBarX() + 32;
    }

    /** Two buttons side by side. */
    public static class Row implements GuiListExtended.IGuiListEntry {
        private final Minecraft field_148325_a = Minecraft.getMinecraft();
        private final GuiButton field_148323_b;
        private final GuiButton field_148324_c;

        public Row(GuiButton left, GuiButton right) {
            this.field_148323_b = left;
            this.field_148324_c = right;
        }

        @Override
        public void drawEntry(int index, int x, int y, int listWidth, int slotHeight, Tessellator tessellator, int mouseX, int mouseY, boolean isSelected) {
            for (GuiButton button : new GuiButton[] {field_148323_b, field_148324_c}) {
                if (button == null) continue;
                button.yPosition = y;
                button.drawButton(field_148325_a, mouseX, mouseY);
            }
        }

        private boolean press(GuiButton button, int mouseX, int mouseY) {
            if (button == null || !button.mousePressed(field_148325_a, mouseX, mouseY)) return false;
            if (button instanceof GuiOptionButton option) {
                GameSettings settings = Minecraft.mcc$get$gameSettings(field_148325_a);
                settings.setOptionValue(option.returnEnumOptions(), 1);
                button.displayString = settings.getKeyBinding(GameSettings.Options.getEnumOptions(button.id));
            }
            return true;
        }

        @Override
        public boolean mousePressed(int index, int mouseX, int mouseY, int button, int relativeX, int relativeY) {
            return press(field_148323_b, mouseX, mouseY) || press(field_148324_c, mouseX, mouseY);
        }

        @Override
        public void mouseReleased(int index, int mouseX, int mouseY, int button, int relativeX, int relativeY) {
            if (field_148323_b != null) field_148323_b.mouseReleased(mouseX, mouseY);
            if (field_148324_c != null) field_148324_c.mouseReleased(mouseX, mouseY);
        }
    }
}
