package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;

/**
 * Minecraft fields a legacy mod's mixin {@code @Shadow}s that 1.21.1 retyped or removed ({@code $get$} rows of {@code mc-calls.tsv}):
 * <ul>
 *   <li>{@code ApplyBonusCount.enchantment}: the enchantment, a {@code Holder} now (Curios adds its fortune bonus when the function's enchantment is
 *   Fortune).</li>
 *   <li>{@code Gui.screenWidth} / {@code screenHeight}: the scaled window size the HUD drew in; 1.21.1 asks the graphics for it each frame
 *   (Structure Gel draws its portal overlay over the whole screen).</li>
 * </ul>
 */
public final class ShadowFields1201 {
    private ShadowFields1201() {}

    private static final VarHandle BONUS_ENCHANTMENT = handle(ApplyBonusCount.class, "enchantment", Holder.class);

    private static VarHandle handle(Class<?> owner, String name, Class<?> type) {
        try {
            return MethodHandles.privateLookupIn(owner, MethodHandles.lookup()).findVarHandle(owner, name, type);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** 1.20.1 {@code ApplyBonusCount.enchantment}. */
    @SuppressWarnings("unchecked")
    public static LegacyEnchantment bonusEnchantment(ApplyBonusCount function) {
        Holder<Enchantment> holder = BONUS_ENCHANTMENT == null ? null : (Holder<Enchantment>) BONUS_ENCHANTMENT.get(function);
        return holder == null ? null : LegacyEnchantments.legacy(holder);
    }

    /**
     * 1.19.2 {@code ItemRenderer.blitOffset} (a GUI item drew at z {@code 100 + blitOffset}; the shadow moved with the GUI item drawing to
     * {@code GuiGraphics}): 1.21.1 draws a GUI item at pose z 150, so 50 puts what a mod draws "over the item" over it again (Supplementaries' quiver
     * and ammo overlays).
     */
    public static float guiBlitOffset(Object graphics) {
        return 50.0F;
    }

    /**
     * A write of {@code Gui.screenWidth/screenHeight} (a {@code Gui} subclass setting the size before it draws, Create's overlays): 1.21.1's
     * {@code Gui} keeps no size, and the reads answer the window's scaled size, which is what the overlay wrote.
     */
    public static void setGuiScreenSize(Object gui, int value) {}

    /** 1.20.1 {@code Gui.screenWidth}. */
    public static int guiScreenWidth(Object gui) {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    /** 1.20.1 {@code Gui.screenHeight}. */
    public static int guiScreenHeight(Object gui) {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }
}
