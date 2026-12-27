package legacyconnector.v1_7_10.net.minecraft.client.gui.inventory;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiButton;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderHelper;
import legacyconnector.v1_7_10.net.minecraft.client.resources.I18n;
import legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.inventory.ContainerBeacon;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.network.play.client.C17PacketCustomPayload;
import legacyconnector.v1_7_10.net.minecraft.potion.Potion;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityBeacon;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** 1.7.10's screen of a beacon (mods open it for a beacon of their own); the game's own is announced to mods as one of these. */
public class GuiBeacon extends GuiContainer {
    private static final ResourceLocation beaconGuiTextures = new ResourceLocation("textures/gui/container/beacon.png");
    private TileEntityBeacon tileBeacon;
    private ConfirmButton beaconConfirmButton;
    private boolean buttonsNotDrawn;

    public GuiBeacon(InventoryPlayer inventory, TileEntityBeacon beacon) {
        super(new ContainerBeacon(inventory, beacon));
        this.tileBeacon = beacon;
        this.xSize = 230;
        this.ySize = 219;
    }

    /** For a stand-in of the game's own window ({@code ModernViews1710}). After the public one: a mixin that names only {@code <init>} means the first. */
    protected GuiBeacon(ContainerBeacon view) {
        super(view);
        this.tileBeacon = view.func_148327_e();
        this.xSize = 230;
        this.ySize = 219;
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.add(beaconConfirmButton = new ConfirmButton(-1, guiLeft + 164, guiTop + 107));
        buttonList.add(new CancelButton(-2, guiLeft + 190, guiTop + 107));
        buttonsNotDrawn = true;
        beaconConfirmButton.enabled = false;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (buttonsNotDrawn && tileBeacon.getLevels() >= 0) {
            buttonsNotDrawn = false;
            for (int tier = 0; tier <= 2; ++tier) {
                int count = TileEntityBeacon.effectsList[tier].length;
                int wide = count * 22 + (count - 1) * 2;
                for (int i = 0; i < count; ++i) {
                    power(TileEntityBeacon.effectsList[tier][i].id, guiLeft + 76 + i * 24 - wide / 2, guiTop + 22 + tier * 25, tier, tileBeacon.getPrimaryEffect());
                }
            }
            int tier = 3;
            int count = TileEntityBeacon.effectsList[tier].length + 1;
            int wide = count * 22 + (count - 1) * 2;
            for (int i = 0; i < count - 1; ++i) {
                power(TileEntityBeacon.effectsList[tier][i].id, guiLeft + 167 + i * 24 - wide / 2, guiTop + 47, tier, tileBeacon.getSecondaryEffect());
            }
            if (tileBeacon.getPrimaryEffect() > 0) {
                power(tileBeacon.getPrimaryEffect(), guiLeft + 167 + (count - 1) * 24 - wide / 2, guiTop + 47, tier, tileBeacon.getSecondaryEffect());
            }
        }
        beaconConfirmButton.enabled = tileBeacon.getStackInSlot(0) != null && tileBeacon.getPrimaryEffect() > 0;
    }

    private void power(int effect, int x, int y, int tier, int chosen) {
        PowerButton button = new PowerButton(tier << 8 | effect, x, y, effect, tier);
        buttonList.add(button);
        if (tier >= tileBeacon.getLevels()) button.enabled = false;
        else if (effect == chosen) button.func_146140_b(true);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == -2) {
            mc.displayGuiScreen(null);
        } else if (button.id == -1) {
            ByteBuf data = Unpooled.buffer();
            try {
                data.writeInt(tileBeacon.getPrimaryEffect());
                data.writeInt(tileBeacon.getSecondaryEffect());
                mc.getNetHandler().addToSendQueue(new C17PacketCustomPayload("MC|Beacon", data));
            } catch (Exception e) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/Gui").error("Couldn't send beacon info", e);
            } finally {
                data.release();
            }
            mc.displayGuiScreen(null);
        } else if (button instanceof PowerButton power) {
            if (power.func_146141_c()) return;
            int effect = button.id & 255;
            if (button.id >> 8 < 3) tileBeacon.setPrimaryEffect(effect);
            else tileBeacon.setSecondaryEffect(effect);
            buttonList.clear();
            initGui();
            updateScreen();
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        RenderHelper.disableStandardItemLighting();
        drawCenteredString(fontRendererObj, I18n.format("tile.beacon.primary"), 62, 10, 14737632);
        drawCenteredString(fontRendererObj, I18n.format("tile.beacon.secondary"), 169, 10, 14737632);
        for (Object o : buttonList) {
            GuiButton button = (GuiButton) o;
            if (button.isMouseOver()) {
                button.drawButtonForegroundLayer(mouseX - guiLeft, mouseY - guiTop);
                break;
            }
        }
        RenderHelper.enableGUIStandardItemLighting();
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        RenderContext.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(beaconGuiTextures);
        int left = (width - xSize) / 2;
        int top = (height - ySize) / 2;
        drawTexturedModalRect(left, top, 0, 0, xSize, ySize);
        itemRender.zLevel = 100.0F;
        Item[] payments = {Items.emerald, Items.diamond, Items.gold_ingot, Items.iron_ingot};
        for (int i = 0; i < 4; ++i) {
            itemRender.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), new ItemStack(payments[i]), left + 42 + i * 22, top + 109);
        }
        itemRender.zLevel = 0.0F;
    }

    abstract static class Button extends GuiButton {
        private final ResourceLocation field_146145_o;
        private final int field_146144_p;
        private final int field_146143_q;
        private boolean field_146142_r;

        protected Button(int id, int x, int y, ResourceLocation icons, int iconX, int iconY) {
            super(id, x, y, 22, 22, "");
            this.field_146145_o = icons;
            this.field_146144_p = iconX;
            this.field_146143_q = iconY;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!visible) return;
            mc.getTextureManager().bindTexture(beaconGuiTextures);
            RenderContext.color(1.0F, 1.0F, 1.0F, 1.0F);
            hovered = mouseX >= xPosition && mouseY >= yPosition && mouseX < xPosition + width && mouseY < yPosition + height;
            int u = 0;
            if (!enabled) u = width * 2;
            else if (field_146142_r) u = width;
            else if (hovered) u = width * 3;
            drawTexturedModalRect(xPosition, yPosition, u, 219, width, height);
            if (!beaconGuiTextures.equals(field_146145_o)) mc.getTextureManager().bindTexture(field_146145_o);
            drawTexturedModalRect(xPosition + 2, yPosition + 2, field_146144_p, field_146143_q, 18, 18);
        }

        public boolean func_146141_c() {
            return field_146142_r;
        }

        public void func_146140_b(boolean chosen) {
            this.field_146142_r = chosen;
        }
    }

    class CancelButton extends Button {
        public CancelButton(int id, int x, int y) {
            super(id, x, y, beaconGuiTextures, 112, 220);
        }

        @Override
        public void drawButtonForegroundLayer(int mouseX, int mouseY) {
            drawCreativeTabHoveringText(I18n.format("gui.cancel"), mouseX, mouseY);
        }
    }

    class ConfirmButton extends Button {
        public ConfirmButton(int id, int x, int y) {
            super(id, x, y, beaconGuiTextures, 90, 220);
        }

        @Override
        public void drawButtonForegroundLayer(int mouseX, int mouseY) {
            drawCreativeTabHoveringText(I18n.format("gui.done"), mouseX, mouseY);
        }
    }

    class PowerButton extends Button {
        private final int field_146149_p;
        private final int field_146148_q;

        public PowerButton(int id, int x, int y, int effect, int tier) {
            super(id, x, y, inventoryBackground, Potion.potionTypes[effect].getStatusIconIndex() % 8 * 18, 198 + Potion.potionTypes[effect].getStatusIconIndex() / 8 * 18);
            this.field_146149_p = effect;
            this.field_146148_q = tier;
        }

        @Override
        public void drawButtonForegroundLayer(int mouseX, int mouseY) {
            String name = I18n.format(Potion.potionTypes[field_146149_p].getName());
            if (field_146148_q >= 3 && field_146149_p != Potion.regeneration.id) name += " II";
            drawCreativeTabHoveringText(name, mouseX, mouseY);
        }
    }
}
