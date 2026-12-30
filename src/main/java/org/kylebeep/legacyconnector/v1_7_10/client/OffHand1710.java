package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelBiped;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The item in the left hand of a player a mod's own renderer draws. 1.7.10 had no such hand, so {@code RenderPlayer} knows none, and the game's own layers do
 * not run for such a player: a shield or torch there was held and not seen. It sits where the game holds it.
 */
public final class OffHand1710 {
    private OffHand1710() {}

    private static ItemStack held(Object player) {
        return player instanceof Player p ? p.getOffhandItem() : ItemStack.EMPTY;
    }

    /** Raises the left arm a little, as the right one with an item; returns the models it did that to. One a mod raised itself stays. */
    public static List<ModelBiped> raise(Object player, ModelBiped... models) {
        return raiseIf(!held(player).isEmpty(), models);
    }

    static List<ModelBiped> raiseIf(boolean holds, ModelBiped... models) {
        var raised = new ArrayList<ModelBiped>(models.length);
        if (!holds) return raised;
        for (ModelBiped m : models) {
            if (m == null || m.heldItemLeft != 0) continue;
            m.heldItemLeft = 1;
            raised.add(m);
        }
        return raised;
    }

    /** Draws it in the arm, which is posed already. */
    public static void render(Object player, ModelRenderer leftArm) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        inHand(held(player), leftArm, stack -> mc.getItemRenderer().renderStatic((Player) player, stack, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, true,
                RenderContext.pose(), RenderContext.buffers(), (net.minecraft.world.level.Level) (Object) mc.level, RenderContext.light(), RenderContext.overlay(), 0));
    }

    /** ItemInHandLayer's place for the left hand. */
    static void inHand(ItemStack stack, ModelRenderer leftArm, Consumer<ItemStack> draw) {
        if (stack.isEmpty() || leftArm == null || RenderContext.pose() == null) return;
        RenderContext.push();
        try {
            leftArm.postRender(0.0625F);
            RenderContext.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
            RenderContext.rotate(180.0F, 0.0F, 1.0F, 0.0F);
            RenderContext.translate(-1.0F / 16.0F, 0.125F, -0.625F);
            draw.accept(stack);
        } finally {
            RenderContext.pop();
        }
    }
}
