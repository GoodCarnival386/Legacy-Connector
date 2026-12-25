package legacyconnector.v1_7_10.net.minecraft.client.renderer.tileentity;

import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntitySign;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/**
 * 1.7.10's sign renderer. Mods extend it, draw something of their own for some signs and leave the others to {@code super}: the modern sign, at the legacy
 * offset. A sign tile entity a mod keeps without a block (a preview) is drawn as an oak sign with its lines, turned by its block and metadata.
 */
public class TileEntitySignRenderer extends TileEntitySpecialRenderer {
    public void renderTileEntityAt(TileEntitySign te, double x, double y, double z, float partialTicks) {
        var pose = RenderContext.pose();
        var buffers = RenderContext.buffers();
        if (te == null || pose == null || buffers == null) return;
        SignBlockEntity sign = te.mcc$modern();
        if (sign == null) sign = mcc$standIn(te);
        pose.pushPose();
        try {
            pose.translate(x, y, z);
            org.kylebeep.legacyconnector.core.client.ReplacedSignRenderer.drawModern(sign, partialTicks, pose, buffers, RenderContext.vertexLight());
        } finally {
            pose.popPose();
        }
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        if (te instanceof TileEntitySign sign) renderTileEntityAt(sign, x, y, z, partialTicks);
    }

    private static SignBlockEntity mcc$standIn(TileEntitySign te) {
        int meta = Math.max(0, te.getBlockMetadata());
        var state = te.getBlockType() == Blocks.wall_sign
                ? net.minecraft.world.level.block.Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING,
                        meta < 2 || meta > 5 ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.from3DDataValue(meta))
                : net.minecraft.world.level.block.Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, meta & 15);
        var sign = new SignBlockEntity(new net.minecraft.core.BlockPos(te.xCoord, te.yCoord, te.zCoord), state);
        var text = sign.getFrontText();
        for (int i = 0; i < 4; i++) if (te.signText[i] != null) text = text.setMessage(i, net.minecraft.network.chat.Component.literal(te.signText[i]));
        sign.frontText = text; // setText tells the level, which it has none of
        return sign;
    }
}
