package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;

/** A mod's player renderer that draws an arm of its own. */
public class ArmRenderer extends RenderPlayer {
    @Override
    public void renderFirstPersonArm(EntityPlayer player) {}

    /** One that leaves the arm alone. */
    public static class Plain extends RenderPlayer {}
}
