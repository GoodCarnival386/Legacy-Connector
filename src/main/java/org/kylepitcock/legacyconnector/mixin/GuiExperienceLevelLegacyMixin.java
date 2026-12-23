package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.Gui1192;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Up to 1.20.1 {@code Gui.renderExperienceBar} drew the bar and then the level's number; 1.21.1 draws the number in {@code renderExperienceLevel}. Hooks at
 * the old read of the level and at the old end run in these two methods, around the number and only when the bar shows (S rows of mixin-targets.tsv).
 */
@Mixin(value = Gui.class, priority = 100)
public abstract class GuiExperienceLevelLegacyMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private boolean isExperienceBarVisible() {
        throw new AssertionError();
    }

    @Unique
    private GuiGraphics legacyconnector$graphics;
    @Unique
    private Runnable legacyconnector$number;

    @WrapMethod(method = "renderExperienceLevel")
    private void legacyconnector$aroundTheNumber(GuiGraphics graphics, DeltaTracker delta, Operation<Void> original) {
        if (this.minecraft.player == null || !this.isExperienceBarVisible()) {
            original.call(graphics, delta);
            return;
        }
        this.legacyconnector$graphics = graphics;
        this.legacyconnector$number = () -> original.call(graphics, delta);
        try {
            this.lc$experienceLevel(Gui1192.pose(graphics), graphics.guiWidth() / 2 - 91);
        } finally {
            this.legacyconnector$graphics = null;
            this.legacyconnector$number = null;
        }
    }

    /** The second half of {@code renderExperienceBar(PoseStack, int)}, 1.16 to 1.19.2. The read of the level is the hooks' point. */
    public void lc$experienceLevel(PoseStack pose, int x) {
        int level = this.minecraft.player.experienceLevel;
        this.lc$experienceLevel(this.legacyconnector$graphics, x);
    }

    /** The second half of 1.20.1's {@code renderExperienceBar(GuiGraphics, int)}. */
    public void lc$experienceLevel(GuiGraphics graphics, int x) {
        int level = this.minecraft.player.experienceLevel;
        this.legacyconnector$number.run();
    }
}
