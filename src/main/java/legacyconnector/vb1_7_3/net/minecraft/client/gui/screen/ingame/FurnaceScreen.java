package legacyconnector.vb1_7_3.net.minecraft.client.gui.screen.ingame;

import legacyconnector.vb1_7_3.net.minecraft.block.entity.FurnaceBlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerInventory;
import legacyconnector.vb1_7_3.net.minecraft.screen.FurnaceScreenHandler;
import org.kylebeep.legacyconnector.vb1_7_3.GuiDrawB173;

/** Beta 1.7.3 {@code GuiFurnace}: the furnace's slots with its flame and arrow, drawn from {@code /gui/furnace.png}. */
public class FurnaceScreen extends HandledScreen {
    private FurnaceBlockEntity furnaceBlockEntity;

    public FurnaceScreen(PlayerInventory inventory, FurnaceBlockEntity furnace) {
        super(new FurnaceScreenHandler(inventory, furnace));
        furnaceBlockEntity = furnace;
    }

    @Override
    protected void drawForeground() {
        textRenderer.draw("Furnace", 60, 6, 0x404040);
        textRenderer.draw("Inventory", 8, backgroundHeight - 96 + 2, 0x404040);
    }

    @Override
    protected void drawBackground(float delta) {
        int texture = minecraft.textureManager.getTextureId("/gui/furnace.png");
        GuiDrawB173.color(1.0F, 1.0F, 1.0F, 1.0F);
        GuiDrawB173.bind(texture);
        int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
        drawTexture(x, y, 0, 0, backgroundWidth, backgroundHeight);
        if (furnaceBlockEntity.isBurning()) {
            int fuel = furnaceBlockEntity.getFuelTimeDelta(12);
            drawTexture(x + 56, y + 36 + 12 - fuel, 176, 12 - fuel, 14, fuel + 2);
        }
        drawTexture(x + 79, y + 34, 176, 14, furnaceBlockEntity.getCookTimeDelta(24) + 1, 16);
    }
}
