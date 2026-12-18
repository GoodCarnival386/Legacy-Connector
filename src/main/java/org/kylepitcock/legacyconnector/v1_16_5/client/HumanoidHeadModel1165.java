package org.kylepitcock.legacyconnector.v1_16_5.client;

import net.minecraft.client.model.SkullModel;

/**
 * 1.16's {@code HumanoidHeadModel} (MCP {@code HumanoidHeadModel}): the player and zombie head block's model, a skull model with the hat layer over
 * it. 1.17 folded it into {@code SkullModel}, which bakes the same head and hat from {@code createHumanoidHeadLayer()} (64 x 64, hat at 32, 0
 * inflated by 0.25). Mods build it with {@code new} for their own head-shaped block entity renderers.
 */
public class HumanoidHeadModel1165 extends SkullModel {
    public HumanoidHeadModel1165() {
        super(SkullModel.createHumanoidHeadLayer().bakeRoot());
    }
}
