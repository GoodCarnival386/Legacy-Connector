package legacyconnector.v1_12_2.net.minecraft.client.gui;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.Container;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerRepair;
import legacyconnector.v1_12_2.net.minecraft.inventory.IContainerListener;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.inventory.Slot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketCustomPayload;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.org.lwjgl.input.Keyboard;

/**
 * 1.12.2's anvil screen over a {@link ContainerRepair}: mods extend it for anvils of their own (Forge has it take their container from a field) and ask
 * for it. The game's own anvil is announced to mods as one of these.
 */
public class GuiRepair extends GuiContainer implements IContainerListener {
    private static final ResourceLocation ANVIL_RESOURCE = new ResourceLocation("textures/gui/container/anvil.png");
    private final ContainerRepair anvil;
    private GuiTextField nameField;
    private final InventoryPlayer playerInventory;

    public GuiRepair(InventoryPlayer inventoryIn, World worldIn) {
        super(new ContainerRepair(inventoryIn, worldIn, Minecraft.mcc$get$player(Minecraft.getMinecraft())));
        this.playerInventory = inventoryIn;
        this.anvil = (ContainerRepair) this.inventorySlots;
    }

    /** For a stand-in of the game's own window ({@code ModernScreens1122}). After the public one: a mixin that names only {@code <init>} means the first. */
    protected GuiRepair(ContainerRepair view, InventoryPlayer inventoryIn) {
        super(view);
        this.playerInventory = inventoryIn;
        this.anvil = view;
    }

    @Override
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        int left = (width - xSize) / 2;
        int top = (height - ySize) / 2;
        nameField = new GuiTextField(0, fontRenderer, left + 62, top + 24, 103, 12);
        nameField.setTextColor(-1);
        nameField.setDisabledTextColour(-1);
        nameField.setEnableBackgroundDrawing(false);
        nameField.setMaxStringLength(35);
        inventorySlots.removeListener(this);
        inventorySlots.addListener(this);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
        inventorySlots.removeListener(this);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        GlStateManager.disableLighting();
        GlStateManager.disableBlend();
        fontRenderer.drawString(I18n.format("container.repair"), 60, 6, 4210752);
        if (anvil.maximumCost > 0) {
            int color = 8453920;
            boolean show = true;
            String text = I18n.format("container.repair.cost", anvil.maximumCost);
            EntityPlayer player = playerInventory == null || playerInventory.player == null ? Minecraft.mcc$get$player(mc) : playerInventory.player;
            if (anvil.maximumCost >= 40 && !player.isCreative()) {
                text = I18n.format("container.repair.expensive");
                color = 16736352;
            } else if (!anvil.getSlot(2).getHasStack()) {
                show = false;
            } else if (!anvil.getSlot(2).canTakeStack(player)) {
                color = 16736352;
            }
            if (show) {
                int shadow = 0xFF000000 | (color & 16579836) >> 2 | color & 0xFF000000;
                int x = xSize - 8 - fontRenderer.getStringWidth(text);
                if (fontRenderer.getUnicodeFlag()) {
                    drawRect(x - 3, 65, xSize - 7, 77, -16777216);
                    drawRect(x - 2, 66, xSize - 8, 76, -12895429);
                } else {
                    fontRenderer.drawString(text, x, 68, shadow);
                    fontRenderer.drawString(text, x + 1, 67, shadow);
                    fontRenderer.drawString(text, x + 1, 68, shadow);
                }
                fontRenderer.drawString(text, x, 67, color);
            }
        }
        GlStateManager.enableLighting();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (nameField != null && nameField.textboxKeyTyped(typedChar, keyCode)) renameItem();
        else super.keyTyped(typedChar, keyCode);
    }

    private void renameItem() {
        String name = nameField.getText();
        Slot slot = anvil.getSlot(0);
        if (slot != null && slot.getHasStack() && !slot.getStack().hasDisplayName() && name.equals(slot.getStack().getDisplayName())) name = "";
        anvil.updateItemName(name);
        // the server works out the renamed item from the name it is told
        var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
        if (connection != null) connection.send(new CPacketCustomPayload("MC|ItemName", new PacketBuffer(io.netty.buffer.Unpooled.buffer()).writeString(name)).mcc$modern());
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (nameField != null) nameField.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
        GlStateManager.disableLighting();
        GlStateManager.disableBlend();
        if (nameField != null) nameField.drawTextBox();
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(ANVIL_RESOURCE);
        int left = (width - xSize) / 2;
        int top = (height - ySize) / 2;
        drawTexturedModalRect(left, top, 0, 0, xSize, ySize);
        drawTexturedModalRect(left + 59, top + 20, 0, ySize + (anvil.getSlot(0).getHasStack() ? 0 : 16), 110, 16);
        if ((anvil.getSlot(0).getHasStack() || anvil.getSlot(1).getHasStack()) && !anvil.getSlot(2).getHasStack()) {
            drawTexturedModalRect(left + 99, top + 45, xSize, 0, 28, 21);
        }
    }

    @Override
    public void sendAllContents(Container containerToSend, NonNullList<ItemStack> itemsList) {
        sendSlotContents(containerToSend, 0, containerToSend.getSlot(0).getStack());
    }

    @Override
    public void sendSlotContents(Container containerToSend, int slotInd, ItemStack stack) {
        if (slotInd != 0 || nameField == null) return;
        nameField.setText(stack.isEmpty() ? "" : stack.getDisplayName());
        nameField.setEnabled(!stack.isEmpty());
        if (!stack.isEmpty()) renameItem();
    }

    @Override
    public void sendWindowProperty(Container containerIn, int varToUpdate, int newValue) {
    }

    @Override
    public void sendAllWindowProperties(Container containerIn, IInventory inventory) {
    }
}
