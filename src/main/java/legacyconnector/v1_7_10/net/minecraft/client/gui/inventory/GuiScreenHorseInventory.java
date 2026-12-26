package legacyconnector.v1_7_10.net.minecraft.client.gui.inventory;

import legacyconnector.v1_7_10.net.minecraft.client.resources.I18n;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityHorse;
import legacyconnector.v1_7_10.net.minecraft.inventory.ContainerHorseInventory;
import legacyconnector.v1_7_10.net.minecraft.inventory.IInventory;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** 1.7.10's horse screen: saddle, armour, the bags of a chested one, and the animal itself. Mods extend it for the mounts they add. */
public class GuiScreenHorseInventory extends GuiContainer {
    private static final ResourceLocation horseGuiTextures = new ResourceLocation("textures/gui/container/horse.png");
    private IInventory field_147030_v;
    private IInventory field_147029_w;
    private EntityHorse field_147034_x;
    private float field_147033_y;
    private float field_147032_z;

    public GuiScreenHorseInventory(IInventory playerInventory, IInventory horseInventory, EntityHorse horse) {
        super(new ContainerHorseInventory(playerInventory, horseInventory, horse));
        this.field_147030_v = playerInventory;
        this.field_147029_w = horseInventory;
        this.field_147034_x = horse;
        this.allowUserInput = false;
    }

    private static String mcc$name(IInventory inventory) {
        return inventory.hasCustomInventoryName() ? inventory.getInventoryName() : I18n.format(inventory.getInventoryName());
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString(mcc$name(field_147029_w), 8, 6, 4210752);
        fontRendererObj.drawString(mcc$name(field_147030_v), 8, ySize - 96 + 2, 4210752);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        RenderContext.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(horseGuiTextures);
        int left = (width - xSize) / 2;
        int top = (height - ySize) / 2;
        drawTexturedModalRect(left, top, 0, 0, xSize, ySize);
        // 1.7.10's sheet had the saddle's frame painted into the window; the sheet both versions share has it where 1.12.2 keeps it
        drawTexturedModalRect(left + 7, top + 17, 18, ySize + 54, 18, 18);
        if (field_147034_x.isChested()) drawTexturedModalRect(left + 79, top + 17, 0, ySize, 90, 54);
        if (field_147034_x.canWearArmor()) drawTexturedModalRect(left + 7, top + 35, 0, ySize + 54, 18, 18);
        GuiInventory.drawEntityOnScreen(left + 51, top + 60, 17, left + 51 - field_147033_y, top + 75 - 50 - field_147032_z, field_147034_x);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        field_147033_y = mouseX;
        field_147032_z = mouseY;
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
