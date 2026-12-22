package legacyconnector.v1_6_4.net.minecraft.src;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer;
import org.kylepitcock.legacyconnector.v1_6_4.bridge.RenderPlayerHooks;

/** An add-on's object for the player renderer ({@link RenderPlayerAPI}). */
public abstract class RenderPlayerBase {
    protected final RenderPlayer renderPlayer;

    public RenderPlayerBase(RenderPlayerAPI renderPlayerAPI) {
        this.renderPlayer = renderPlayerAPI.renderPlayer;
    }

    public void beforeRenderSpecials(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, float partialTicks) {}

    /** The override registered before this one; the game's own layers (armour, held item, cape) are drawn by the modern renderer already. */
    public void renderSpecials(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, float partialTicks) {
        RenderPlayerHooks.next(this, player, partialTicks);
    }

    public void afterRenderSpecials(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, float partialTicks) {}
}
