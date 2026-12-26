package legacyconnector.v1_7_10.net.minecraft.client.gui;

import java.util.Arrays;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.client.resources.I18n;
import legacyconnector.v1_7_10.net.minecraft.client.settings.GameSettings;
import legacyconnector.v1_7_10.net.minecraft.client.settings.KeyBinding;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;

/** The key binding list of {@link GuiControls}: a header per category, then each binding with its key button and a reset button. */
public class GuiKeyBindingList extends GuiListExtended {
    private final GuiControls field_148191_k;
    private final Minecraft mc;
    private final GuiListExtended.IGuiListEntry[] listEntries;
    private int maxListLabelWidth;

    public GuiKeyBindingList(GuiControls controls, Minecraft mcIn) {
        super(mcIn, controls.width, controls.height, 63, controls.height - 32, 20);
        this.field_148191_k = controls;
        this.mc = mcIn;
        KeyBinding[] keys = mcc$keys(mcIn).clone();
        Arrays.sort(keys);
        java.util.List<IGuiListEntry> entries = new java.util.ArrayList<>();
        String category = null;
        for (KeyBinding key : keys) {
            String c = key.getKeyCategory();
            if (!c.equals(category)) {
                category = c;
                entries.add(new CategoryEntry(c));
            }
            int w = mcIn.fontRenderer.getStringWidth(I18n.format(key.getKeyDescription()));
            if (w > maxListLabelWidth) maxListLabelWidth = w;
            entries.add(new KeyEntry(key));
        }
        this.listEntries = entries.toArray(new IGuiListEntry[0]);
    }

    static KeyBinding[] mcc$keys(Minecraft mc) {
        GameSettings settings = Minecraft.mcc$get$gameSettings(mc);
        return settings == null || settings.keyBindings == null ? new KeyBinding[0] : settings.keyBindings;
    }

    @Override
    protected int getSize() {
        return listEntries.length;
    }

    @Override
    public GuiListExtended.IGuiListEntry getListEntry(int index) {
        return listEntries[index];
    }

    @Override
    protected int getScrollBarX() {
        return super.getScrollBarX() + 15;
    }

    @Override
    public int getListWidth() {
        return super.getListWidth() + 32;
    }

    public class CategoryEntry implements GuiListExtended.IGuiListEntry {
        private final String labelText;
        private final int labelWidth;

        public CategoryEntry(String name) {
            this.labelText = I18n.format(name);
            this.labelWidth = mc.fontRenderer.getStringWidth(labelText);
        }

        @Override
        public void drawEntry(int index, int x, int y, int listWidth, int slotHeight, Tessellator tessellator, int mouseX, int mouseY, boolean isSelected) {
            mc.fontRenderer.drawString(labelText, field_148191_k.width / 2 - labelWidth / 2, y + slotHeight - mc.fontRenderer.FONT_HEIGHT - 1, 16777215);
        }

        @Override
        public boolean mousePressed(int index, int mouseX, int mouseY, int button, int relativeX, int relativeY) {
            return false;
        }

        @Override
        public void mouseReleased(int index, int mouseX, int mouseY, int button, int relativeX, int relativeY) {
        }
    }

    public class KeyEntry implements GuiListExtended.IGuiListEntry {
        private final KeyBinding field_148282_b;
        private final String field_148283_c;
        private final GuiButton btnChangeKeyBinding;
        private final GuiButton btnReset;

        private KeyEntry(KeyBinding key) {
            this.field_148282_b = key;
            this.field_148283_c = I18n.format(key.getKeyDescription());
            this.btnChangeKeyBinding = new GuiButton(0, 0, 0, 75, 18, I18n.format(key.getKeyDescription()));
            this.btnReset = new GuiButton(0, 0, 0, 50, 18, I18n.format("controls.reset"));
        }

        @Override
        public void drawEntry(int index, int x, int y, int listWidth, int slotHeight, Tessellator tessellator, int mouseX, int mouseY, boolean isSelected) {
            boolean editing = field_148191_k.buttonId == field_148282_b;
            mc.fontRenderer.drawString(field_148283_c, x + 90 - maxListLabelWidth, y + slotHeight / 2 - mc.fontRenderer.FONT_HEIGHT / 2, 16777215);
            btnReset.xPosition = x + 190;
            btnReset.yPosition = y;
            btnReset.enabled = field_148282_b.getKeyCode() != field_148282_b.getKeyCodeDefault();
            btnReset.drawButton(mc, mouseX, mouseY);
            btnChangeKeyBinding.xPosition = x + 105;
            btnChangeKeyBinding.yPosition = y;
            btnChangeKeyBinding.displayString = GameSettings.getKeyDisplayString(field_148282_b.getKeyCode());
            boolean conflict = false;
            if (field_148282_b.getKeyCode() != 0) {
                for (KeyBinding other : mcc$keys(mc)) {
                    if (other != field_148282_b && other.getKeyCode() == field_148282_b.getKeyCode()) {
                        conflict = true;
                        break;
                    }
                }
            }
            if (editing) {
                btnChangeKeyBinding.displayString = EnumChatFormatting.WHITE + "> " + EnumChatFormatting.YELLOW + btnChangeKeyBinding.displayString + EnumChatFormatting.WHITE + " <";
            } else if (conflict) {
                btnChangeKeyBinding.displayString = EnumChatFormatting.RED + btnChangeKeyBinding.displayString;
            }
            btnChangeKeyBinding.drawButton(mc, mouseX, mouseY);
        }

        @Override
        public boolean mousePressed(int index, int mouseX, int mouseY, int button, int relativeX, int relativeY) {
            if (btnChangeKeyBinding.mousePressed(mc, mouseX, mouseY)) {
                field_148191_k.buttonId = field_148282_b;
                return true;
            }
            if (btnReset.mousePressed(mc, mouseX, mouseY)) {
                Minecraft.mcc$get$gameSettings(mc).setOptionKeyBinding(field_148282_b, field_148282_b.getKeyCodeDefault());
                KeyBinding.resetKeyBindingArrayAndHash();
                return true;
            }
            return false;
        }

        @Override
        public void mouseReleased(int index, int mouseX, int mouseY, int button, int relativeX, int relativeY) {
            btnChangeKeyBinding.mouseReleased(mouseX, mouseY);
            btnReset.mouseReleased(mouseX, mouseY);
        }
    }
}
