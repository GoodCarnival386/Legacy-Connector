package legacyconnector.v1_12_2.net.minecraftforge.fml.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreen;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import legacyconnector.v1_12_2.net.minecraftforge.fml.client.config.ConfigGuiType;
import legacyconnector.v1_12_2.net.minecraftforge.fml.client.config.DummyConfigElement;
import legacyconnector.v1_12_2.net.minecraftforge.fml.client.config.GuiConfig;
import legacyconnector.v1_12_2.net.minecraftforge.fml.client.config.IConfigElement;

/**
 * FML's own config screen factory. Mods extend it and answer {@link #createConfigGui} only: that they have a config screen at all is said here. Its
 * own screen was a page of samples no setting stood behind; the first of them are shown, the lists and sub-pages of samples are not.
 */
public class FMLConfigGuiFactory implements IModGuiFactory {
    private static final Set<RuntimeOptionCategoryElement> fmlCategories = Set.of(new RuntimeOptionCategoryElement("HELP", "FML"));

    @Override
    public boolean hasConfigGui() {
        return true;
    }

    @Override
    public void initialize(Minecraft minecraftInstance) {
    }

    @Override
    public GuiScreen createConfigGui(GuiScreen parent) {
        return new FMLConfigGuiScreen(parent);
    }

    @Override
    public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
        return fmlCategories;
    }

    public static class FMLConfigGuiScreen extends GuiConfig {
        public FMLConfigGuiScreen(GuiScreen parent) {
            super(parent, getConfigElements(), "FML", false, false, I18n.format("fml.config.sample.title"));
        }

        private static List<IConfigElement> getConfigElements() {
            List<IConfigElement> list = new ArrayList<>();
            list.add(new DummyConfigElement<>("imABoolean", true, ConfigGuiType.BOOLEAN, "fml.config.sample.imABoolean").setRequiresMcRestart(true));
            list.add(new DummyConfigElement<>("imAnInteger", 42, ConfigGuiType.INTEGER, "fml.config.sample.imAnInteger", -1, 256).setRequiresMcRestart(true));
            list.add(new DummyConfigElement<>("imADouble", 42.4242D, ConfigGuiType.DOUBLE, "fml.config.sample.imADouble", -1.0D, 256.256D).setRequiresMcRestart(true));
            list.add(new DummyConfigElement<>("imAString", "http://www.montypython.net/scripts/string.php", ConfigGuiType.STRING, "fml.config.sample.imAString")
                    .setRequiresMcRestart(true));
            return list;
        }
    }
}
