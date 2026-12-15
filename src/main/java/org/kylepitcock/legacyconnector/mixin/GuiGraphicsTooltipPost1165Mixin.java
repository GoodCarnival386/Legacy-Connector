package org.kylepitcock.legacyconnector.mixin;

import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_16_5.client.Tooltips1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge 36's tooltip post events ({@link Tooltips1165}): the text a tooltip shows, and the end of its drawing. One flag test while no 1.16 mod listens. */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsTooltipPost1165Mixin {
    @Shadow
    private ItemStack tooltipStack;

    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"),
            require = 0)
    private void legacyconnector$tooltipText(Font font, List<Component> text, Optional<TooltipComponent> image, ItemStack stack, int x, int y, CallbackInfo ci) {
        Tooltips1165.lines(text);
    }

    @Inject(method = "renderComponentTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"),
            require = 0)
    private void legacyconnector$componentText(Font font, List<? extends FormattedText> text, int x, int y, ItemStack stack, CallbackInfo ci) {
        Tooltips1165.lines(text);
    }

    @Inject(method = "renderTooltipInternal", at = @At("TAIL"), require = 0)
    private void legacyconnector$tooltipPost(Font font, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner,
                                             CallbackInfo ci) {
        Tooltips1165.afterTooltip((GuiGraphics) (Object) this, tooltipStack, font, components, x, y, positioner);
    }
}
