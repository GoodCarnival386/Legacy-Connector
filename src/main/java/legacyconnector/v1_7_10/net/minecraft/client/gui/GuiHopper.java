package legacyconnector.v1_7_10.net.minecraft.client.gui;

import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.client.resources.I18n;
import legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.ContainerHopper;
import legacyconnector.v1_7_10.net.minecraft.inventory.IInventory;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** 1.7.10's screen of a hopper (mods open it for a block or cart of their own); the game's own is announced to mods as one of these. */
public class GuiHopper extends GuiContainer {
    private static final ResourceLocation field_147085_u = new ResourceLocation("textures/gui/container/hopper.png");
    private IInventory field_147084_v;
    private IInventory field_147083_w;

    public GuiHopper(InventoryPlayer inventory, IInventory hopper) {
        super(new ContainerHopper(inventory, hopper));
        this.field_147084_v = inventory;
        this.field_147083_w = hopper;
        this.allowUserInput = false;
        this.ySize = 133;
    }

    /** For a stand-in of the game's own window ({@code ModernViews1710}). After the public one: a mixin that names only {@code <init>} means the first. */
    protected GuiHopper(ContainerHopper view, InventoryPlayer inventory, IInventory hopper) {
        super(view);
        this.field_147084_v = inventory;
        this.field_147083_w = hopper;
        this.allowUserInput = false;
        this.ySize = 133;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString(field_147083_w.hasCustomInventoryName() ? field_147083_w.getInventoryName() : I18n.format(field_147083_w.getInventoryName()), 8, 6, 4210752);
        fontRendererObj.drawString(field_147084_v.hasCustomInventoryName() ? field_147084_v.getInventoryName() : I18n.format(field_147084_v.getInventoryName()), 8, ySize - 96 + 2, 4210752);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        RenderContext.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(field_147085_u);
        int left = (width - xSize) / 2;
        int top = (height - ySize) / 2;
        drawTexturedModalRect(left, top, 0, 0, xSize, ySize);
    }
}
