package legacyconnector.v1_7_10.net.minecraft.client.renderer.tileentity;

import java.util.Calendar;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockChest;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelChest;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelLargeChest;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityChest;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * 1.7.10's chest renderer (read from its bytecode). The dispatcher holds it for {@link TileEntityChest}, so a mod's chest that extends that class and binds
 * no renderer of its own is drawn by it: turned by its metadata, the northern or western half drawing a double chest.
 */
public class TileEntityChestRenderer extends TileEntitySpecialRenderer {
    private static final ResourceLocation textureTrappedDouble = new ResourceLocation("textures/entity/chest/trapped_double.png");
    private static final ResourceLocation textureChristmasDouble = new ResourceLocation("textures/entity/chest/christmas_double.png");
    private static final ResourceLocation textureNormalDouble = new ResourceLocation("textures/entity/chest/normal_double.png");
    private static final ResourceLocation textureTrapped = new ResourceLocation("textures/entity/chest/trapped.png");
    private static final ResourceLocation textureChristmas = new ResourceLocation("textures/entity/chest/christmas.png");
    private static final ResourceLocation textureNormal = new ResourceLocation("textures/entity/chest/normal.png");
    private ModelChest simpleChest = new ModelChest();
    private ModelChest largeChest = new ModelLargeChest();
    /** Spelled as MCP did. */
    private boolean isChristams;

    public TileEntityChestRenderer() {
        Calendar calendar = Calendar.getInstance();
        int day = calendar.get(Calendar.DATE);
        if (calendar.get(Calendar.MONTH) + 1 == 12 && day >= 24 && day <= 26) isChristams = true;
    }

    public void renderTileEntityAt(TileEntityChest chest, double x, double y, double z, float partialTicks) {
        int meta = 0;
        if (chest.hasWorldObj()) {
            Block block = chest.getBlockType();
            meta = chest.getBlockMetadata();
            if (block instanceof BlockChest own && meta == 0) {
                own.initMetadata(chest.getWorldObj(), chest.xCoord, chest.yCoord, chest.zCoord);
                meta = chest.getBlockMetadata();
            }
            chest.checkForAdjacentChests();
        }
        if (chest.adjacentChestZNeg != null || chest.adjacentChestXNeg != null) return; // that half draws both
        chest.mcc$refreshLid(); // a view of the game's chest follows it
        boolean single = chest.adjacentChestXPos == null && chest.adjacentChestZPos == null;
        ModelChest model = single ? simpleChest : largeChest;
        bindTexture(mcc$texture(single, chest.getChestType(), isChristams));
        GL11.glPushMatrix();
        GL11.glEnable(32826); // GL_RESCALE_NORMAL
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glTranslatef((float) x, (float) y + 1.0F, (float) z + 1.0F);
        GL11.glScalef(1.0F, -1.0F, -1.0F);
        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
        if (meta == 2 && chest.adjacentChestXPos != null) GL11.glTranslatef(1.0F, 0.0F, 0.0F);
        if (meta == 5 && chest.adjacentChestZPos != null) GL11.glTranslatef(0.0F, 0.0F, -1.0F);
        GL11.glRotatef(mcc$turn(meta), 0.0F, 1.0F, 0.0F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        model.chestLid.rotateAngleX = mcc$lid(chest.prevLidAngle + (chest.lidAngle - chest.prevLidAngle) * partialTicks);
        model.renderAll();
        GL11.glDisable(32826);
        GL11.glPopMatrix();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        renderTileEntityAt((TileEntityChest) te, x, y, z, partialTicks);
    }

    /** The trapped look goes before the Christmas one (1.12.2 turned that round). */
    static ResourceLocation mcc$texture(boolean single, int type, boolean christmas) {
        if (type == 1) return single ? textureTrapped : textureTrappedDouble;
        if (christmas) return single ? textureChristmas : textureChristmasDouble;
        return single ? textureNormal : textureNormalDouble;
    }

    /** Degrees about the upright axis for a chest's metadata: 2 north, 3 south, 4 west, 5 east. */
    static float mcc$turn(int meta) {
        return switch (meta) {
            case 2 -> 180.0F;
            case 4 -> 90.0F;
            case 5 -> -90.0F;
            default -> 0.0F;
        };
    }

    /** The lid's angle in the model: fast at first, slower towards the end. */
    static float mcc$lid(float open) {
        float shut = 1.0F - open;
        return -((1.0F - shut * shut * shut) * (float) Math.PI / 2.0F);
    }
}
