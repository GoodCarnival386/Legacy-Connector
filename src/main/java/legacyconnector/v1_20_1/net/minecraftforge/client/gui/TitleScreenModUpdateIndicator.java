package legacyconnector.v1_20_1.net.minecraftforge.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.VersionChecker;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.neoforge.client.loading.ClientModLoader;

/**
 * Forge 1.20.1's update marker of the title screen's Mods button (NeoForge 1.21.1 dropped the class): it asks the version checker once and draws the
 * blinking star at the button's right edge. Mods subclass it for their own title screens (they override {@link #init} and {@link #render}).
 */
public class TitleScreenModUpdateIndicator extends Screen {
    private static final ResourceLocation VERSION_CHECK_ICONS = ResourceLocation.fromNamespaceAndPath("neoforge", "textures/gui/version_check_icons.png");
    private final Button modButton;
    private VersionChecker.Status showNotification = null;
    private boolean hasCheckedForUpdates = false;

    public TitleScreenModUpdateIndicator(Button modButton) {
        super(Component.translatable("forge.menu.updatescreen.title"));
        this.modButton = modButton;
    }

    @Override
    public void init() {
        if (!hasCheckedForUpdates) {
            if (modButton != null) showNotification = ClientModLoader.checkForUpdates();
            hasCheckedForUpdates = true;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (showNotification == null || !showNotification.shouldDraw() || !FMLConfig.getBoolConfigValue(FMLConfig.ConfigValue.VERSION_CHECK)) return;
        int x = modButton.getX();
        int y = modButton.getY();
        int w = modButton.getWidth();
        int h = modButton.getHeight();
        graphics.blit(VERSION_CHECK_ICONS, x + w - (h / 2 + 4), y + (h / 2 - 4), showNotification.getSheetOffset() * 8,
                showNotification.isAnimated() && ((System.currentTimeMillis() / 800 & 1) == 1) ? 8 : 0, 8, 8, 64, 16);
    }

    public static TitleScreenModUpdateIndicator init(TitleScreen titleScreen, Button modButton) {
        TitleScreenModUpdateIndicator indicator = new TitleScreenModUpdateIndicator(modButton);
        indicator.resize(titleScreen.getMinecraft(), titleScreen.width, titleScreen.height);
        indicator.init();
        return indicator;
    }
}
