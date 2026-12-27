package legacyconnector.v1_7_10.net.minecraft.client.gui;

import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.resources.I18n;
import legacyconnector.v1_7_10.net.minecraft.client.settings.GameSettings;
import legacyconnector.v1_7_10.net.minecraft.client.settings.KeyBinding;

/**
 * 1.7.10's controls screen. Displaying this class itself opens the modern key binds screen (see ClientGui); mods' subclasses run this one: three mouse
 * options, the key binding list, Done and Reset All.
 */
public class GuiControls extends GuiScreen implements MccParented {
    private static final GameSettings.Options[] optionsArr = {GameSettings.Options.INVERT_MOUSE, GameSettings.Options.SENSITIVITY, GameSettings.Options.TOUCHSCREEN};
    protected GuiScreen parentScreen;
    protected String screenTitle = "Controls";
    protected GameSettings options;
    public KeyBinding buttonId;
    public long time;
    private GuiKeyBindingList keyBindingList;
    private GuiButton buttonReset;

    public GuiControls(GuiScreen parent, GameSettings settings) {
        this.parentScreen = parent;
        this.options = settings;
    }

    public GuiScreen mcc$parent() {
        return parentScreen;
    }

    @Override
    public void initGui() {
        keyBindingList = new GuiKeyBindingList(this, mc);
        buttonList.add(new GuiButton(200, width / 2 - 155, height - 29, 150, 20, I18n.format("gui.done")));
        buttonList.add(buttonReset = new GuiButton(201, width / 2 - 155 + 160, height - 29, 150, 20, I18n.format("controls.resetAll")));
        screenTitle = I18n.format("controls.title");
        int i = 0;
        for (GameSettings.Options option : optionsArr) {
            int x = width / 2 - 155 + i % 2 * 160;
            int y = 18 + 24 * (i >> 1);
            if (option.getEnumFloat()) buttonList.add(new GuiOptionSlider(option.returnEnumOrdinal(), x, y, option));
            else buttonList.add(new GuiOptionButton(option.returnEnumOrdinal(), x, y, option, options.getKeyBinding(option)));
            ++i;
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 200) {
            mc.displayGuiScreen(parentScreen);
        } else if (button.id == 201) {
            for (KeyBinding key : GuiKeyBindingList.mcc$keys(mc)) key.setKeyCode(key.getKeyCodeDefault());
            KeyBinding.resetKeyBindingArrayAndHash();
        } else if (button.id < 100 && button instanceof GuiOptionButton option) {
            options.setOptionValue(option.returnEnumOptions(), 1);
            button.displayString = options.getKeyBinding(GameSettings.Options.getEnumOptions(button.id));
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (buttonId != null) {
            options.setOptionKeyBinding(buttonId, -100 + button);
            buttonId = null;
            KeyBinding.resetKeyBindingArrayAndHash();
        } else if (button != 0 || keyBindingList == null || !keyBindingList.func_148179_a(mouseX, mouseY, button)) {
            super.mouseClicked(mouseX, mouseY, button);
        }
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int which) {
        if (which != 0 || keyBindingList == null || !keyBindingList.func_148181_b(mouseX, mouseY, which)) super.mouseMovedOrUp(mouseX, mouseY, which);
    }

    @Override
    protected void keyTyped(char c, int keyCode) {
        if (buttonId != null) {
            options.setOptionKeyBinding(buttonId, keyCode == 1 ? 0 : keyCode);
            buttonId = null;
            time = Minecraft.getSystemTime();
            KeyBinding.resetKeyBindingArrayAndHash();
        } else {
            super.keyTyped(c, keyCode);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        if (keyBindingList != null) keyBindingList.drawScreen(mouseX, mouseY, partialTicks);
        drawCenteredString(fontRendererObj, screenTitle, width / 2, 8, 16777215);
        boolean changed = false;
        for (KeyBinding key : GuiKeyBindingList.mcc$keys(mc)) {
            if (key.getKeyCode() != key.getKeyCodeDefault()) {
                changed = true;
                break;
            }
        }
        if (buttonReset != null) buttonReset.enabled = changed;
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
