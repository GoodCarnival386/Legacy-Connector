package legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity;

import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntitySign;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/**
 * 1.12.2's sign renderer. Mods extend it, draw something of their own for some signs and leave the others to {@code super}: the modern sign, at the legacy
 * offset. A sign tile entity a mod keeps without a block (a preview) is drawn as an oak sign with its lines, turned by its block and metadata.
 */
public class TileEntitySignRenderer extends TileEntitySpecialRenderer<TileEntitySign> {
    @Override
    public void render(TileEntitySign te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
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

    private static SignBlockEntity mcc$standIn(TileEntitySign te) {
        int meta = te.getBlockMetadata();
        var state = te.getBlockType() == Blocks.WALL_SIGN
                ? net.minecraft.world.level.block.Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, mcc$facing(meta))
                : net.minecraft.world.level.block.Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, meta & 15);
        var p = te.getPos();
        var sign = new SignBlockEntity(p == null ? net.minecraft.core.BlockPos.ZERO : new net.minecraft.core.BlockPos(p.getX(), p.getY(), p.getZ()), state);
        var text = sign.getFrontText();
        for (int i = 0; i < 4; i++) if (te.signText[i] != null) text = text.setMessage(i, te.signText[i].mcc$modern());
        sign.frontText = text; // setText tells the level, which it has none of
        return sign;
    }

    private static net.minecraft.core.Direction mcc$facing(int meta) {
        return meta < 2 || meta > 5 ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.from3DDataValue(meta);
    }
}
