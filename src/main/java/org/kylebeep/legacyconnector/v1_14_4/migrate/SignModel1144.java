package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Parts1165;

/** 1.14's {@code SignModel} (board and stick), which mods' sign renderers drew themselves; 1.15 moved it into the sign renderer. */
public class SignModel1144 extends Model {
    private final ModelPart board;
    private final ModelPart stick;

    public SignModel1144() {
        super(Model1144.renderType());
        board = Parts1165.create(64, 32, 0, 0);
        Parts1165.addBox(board, -12.0F, -14.0F, -1.0F, 24, 12, 2, 0.0F);
        stick = Parts1165.create(64, 32, 0, 14);
        Parts1165.addBox(stick, -1.0F, -2.0F, -1.0F, 2, 14, 2, 0.0F);
    }

    /** Draws the sign with the texture the renderer bound. */
    public void render() {
        Model1144.render(board, 0.0625F);
        Model1144.render(stick, 0.0625F);
    }

    /** The stick, hidden for a sign on a wall. */
    public ModelPart getStick() {
        return stick;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        board.render(pose, buffer, light, overlay, color);
        stick.render(pose, buffer, light, overlay, color);
    }
}
