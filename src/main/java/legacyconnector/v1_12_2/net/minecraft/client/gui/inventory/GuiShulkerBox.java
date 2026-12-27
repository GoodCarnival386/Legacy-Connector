package legacyconnector.v1_12_2.net.minecraft.client.gui.inventory;

import legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerShulkerBox;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** 1.12.2's screen of a shulker box; the game's own is announced to mods as one of these. */
public class GuiShulkerBox extends GuiContainer {
    private static final ResourceLocation GUI_TEXTURE = new ResourceLocation("textures/gui/container/shulker_box.png");
    private final InventoryPlayer playerInventory;
    private final IInventory inventory;

    public GuiShulkerBox(InventoryPlayer playerInv, IInventory inventoryIn) {
        super(new ContainerShulkerBox(playerInv, inventoryIn, legacyconnector.v1_12_2.net.minecraft.client.Minecraft.mcc$get$player(legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft())));
        this.playerInventory = playerInv;
        this.inventory = inventoryIn;
        ++this.ySize;
    }

    /** For a stand-in of the game's own window ({@code ModernScreens1122}). After the public one: a mixin that names only {@code <init>} means the first. */
    protected GuiShulkerBox(ContainerShulkerBox view, InventoryPlayer playerInv, IInventory inventoryIn) {
        super(view);
        this.playerInventory = playerInv;
        this.inventory = inventoryIn;
        ++this.ySize;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(inventory.getDisplayName().getUnformattedText(), 8, 6, 4210752);
        fontRenderer.drawString(playerInventory.getDisplayName().getUnformattedText(), 8, ySize - 96 + 2, 4210752);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        RenderContext.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(GUI_TEXTURE);
        int left = (width - xSize) / 2;
        int top = (height - ySize) / 2;
        drawTexturedModalRect(left, top, 0, 0, xSize, ySize);
    }
}
