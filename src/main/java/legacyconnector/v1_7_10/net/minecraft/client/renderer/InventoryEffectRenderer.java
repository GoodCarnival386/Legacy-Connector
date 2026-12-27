package legacyconnector.v1_7_10.net.minecraft.client.renderer;

/** 1.7.10's container screen that shows the player's potion effects beside it (the survival and creative inventories). */
public abstract class InventoryEffectRenderer extends legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer {
    public InventoryEffectRenderer(legacyconnector.v1_7_10.net.minecraft.inventory.Container container) {
        super(container);
    }

    private boolean mcc$effects;

    /** With effects on the player the window moves right to make room for their list. */
    @Override
    public void initGui() {
        super.initGui();
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null && !player.getActiveEffects().isEmpty()) {
            guiLeft = 160 + (width - xSize - 200) / 2;
            mcc$effects = true;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (mcc$effects) org.kylebeep.legacyconnector.v1_7_10.client.LegacyEffectIcons.list(guiLeft - 124, guiTop);
    }
}
