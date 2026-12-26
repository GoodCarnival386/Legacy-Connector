package legacyconnector.v1_7_10.net.minecraft.client.gui;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.resources.I18n;

/** The packs of the folder that are not in use. */
public class GuiResourcePackAvailable extends GuiResourcePackList {
    public GuiResourcePackAvailable(Minecraft mc, int width, int height, List entries) {
        super(mc, width, height, entries);
    }

    @Override
    protected String getListHeader() {
        return I18n.format("resourcePack.available.title");
    }
}
