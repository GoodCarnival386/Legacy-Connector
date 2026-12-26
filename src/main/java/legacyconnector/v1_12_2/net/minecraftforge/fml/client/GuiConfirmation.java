package legacyconnector.v1_12_2.net.minecraftforge.fml.client;

import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiButton;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiOptionButton;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.StartupQuery;

/** FML's yes or no question of a mod while a world loads (see {@link GuiNotification}). */
public class GuiConfirmation extends GuiNotification {
    public GuiConfirmation(StartupQuery query) {
        super(query);
    }

    @Override
    public void initGui() {
        buttonList.add(new GuiOptionButton(0, width / 2 - 155, height - 38, I18n.format("gui.yes")));
        buttonList.add(new GuiOptionButton(1, width / 2 - 155 + 160, height - 38, I18n.format("gui.no")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.enabled && (button.id == 0 || button.id == 1)) {
            FMLClientHandler.instance().showGuiScreen(null);
            query.setResult(button.id == 0);
            query.finish();
        }
    }
}
