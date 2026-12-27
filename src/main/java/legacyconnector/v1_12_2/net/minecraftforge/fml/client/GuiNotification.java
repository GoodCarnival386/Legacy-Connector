package legacyconnector.v1_12_2.net.minecraftforge.fml.client;

import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiButton;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreen;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.StartupQuery;

/** FML's notice of a mod while a world loads: the lines of a {@link StartupQuery}. The layer logs such notices itself; mods extend the screen for their own. */
public class GuiNotification extends GuiScreen {
    protected final StartupQuery query;

    public GuiNotification(StartupQuery query) {
        this.query = query;
    }

    @Override
    public void initGui() {
        buttonList.add(new GuiButton(0, width / 2 - 100, height - 38, I18n.format("gui.done")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.enabled && button.id == 0) {
            FMLClientHandler.instance().showGuiScreen(null);
            query.finish();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        String[] lines = query.getText().split("\n");
        int space = height - 38 - 20;
        int used = Math.min(space, 10 + 10 * lines.length);
        int y = 10 + (space - used) / 2;
        for (String line : lines) {
            if (y >= space) {
                drawCenteredString(fontRenderer, "...", width / 2, y, 16777215);
                break;
            }
            if (!line.isEmpty()) drawCenteredString(fontRenderer, line, width / 2, y, 16777215);
            y += 10;
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
