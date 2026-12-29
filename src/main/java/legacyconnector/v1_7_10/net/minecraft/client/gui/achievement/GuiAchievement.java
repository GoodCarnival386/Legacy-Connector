package legacyconnector.v1_7_10.net.minecraft.client.gui.achievement;

import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer;
import legacyconnector.v1_7_10.net.minecraft.client.gui.Gui;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderHelper;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderItem;
import legacyconnector.v1_7_10.net.minecraft.stats.Achievement;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * 1.7.10's achievement window in the top right corner. The achievements a player earns are advancements and show as the game's toasts; this window
 * is for what a mod shows itself: an achievement it announces, or a hint in its own words that stays until the mod takes it away.
 */
public class GuiAchievement extends Gui {
    private static final ResourceLocation achievementBg = new ResourceLocation("textures/gui/achievement/achievement_background.png");
    private final Minecraft mc;
    /** The two lines, the achievement whose item is shown and the time the window was opened at (0 while it is closed). */
    private String achievementTitle;
    private String achievementDescription;
    private Achievement theAchievement;
    private long notificationTime;
    private RenderItem renderItem;
    private boolean permanentNotification;

    public GuiAchievement() {
        this(null);
    }

    public GuiAchievement(Minecraft mc) {
        this.mc = mc;
    }

    /** Shows "Achievement get!" with the achievement's name for three seconds. */
    public void displayAchievement(Achievement achievement) {
        achievementTitle = legacyconnector.v1_7_10.net.minecraft.client.resources.I18n.format("achievement.get");
        achievementDescription = achievement.getStatName().getUnformattedText();
        notificationTime = Minecraft.getSystemTime();
        theAchievement = achievement;
        permanentNotification = false;
    }

    /** Shows the achievement's description until {@link #clearAchievements} (vanilla's hint to open the inventory). */
    public void displayUnformattedAchievement(Achievement achievement) {
        achievementTitle = achievement.getStatName().getUnformattedText();
        achievementDescription = achievement.getDescription();
        notificationTime = Minecraft.getSystemTime() + 2500L;
        theAchievement = achievement;
        permanentNotification = true;
    }

    /** 1.6.4's name of {@link #displayUnformattedAchievement}. */
    public void queueAchievementInformation(Achievement achievement) {
        displayUnformattedAchievement(achievement);
    }

    public void func_146256_a(Achievement achievement) {
        displayAchievement(achievement);
    }

    public void func_146255_b(Achievement achievement) {
        displayUnformattedAchievement(achievement);
    }

    public void clearAchievements() {
        theAchievement = null;
        notificationTime = 0L;
    }

    public boolean mcc$open() {
        return theAchievement != null && notificationTime != 0L;
    }

    /** Whether the window stays until it is taken away, and its lines: a hint has one, an achievement two. */
    public java.util.List<String> mcc$lines() {
        if (!mcc$open()) return java.util.List.of();
        return permanentNotification ? java.util.List.of(String.valueOf(achievementDescription))
                : java.util.List.of(String.valueOf(achievementTitle), String.valueOf(achievementDescription));
    }

    /** Draws the window. The game calls it every frame, below the modern toasts, in GUI-scaled pixels from the top left (1.7.10 set those up here). */
    public void updateAchievementWindow() {
        if (!mcc$open() || Minecraft.mcc$get$thePlayer(mcc$client()) == null) return;
        double progress = (double) (Minecraft.getSystemTime() - notificationTime) / 3000.0D;
        if (!permanentNotification) {
            if (progress < 0.0D || progress > 1.0D) {
                notificationTime = 0L;
                return;
            }
        } else if (progress > 0.5D) {
            progress = 0.5D;
        }
        var gui = org.kylebeep.legacyconnector.v1_7_10.client.RenderContext.gui();
        if (gui == null) return;
        GL11.glDisable(2929);
        GL11.glDepthMask(false);
        int x = gui.guiWidth() - 160;
        int y = -mcc$above(progress);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glEnable(3553);
        mcc$client().getTextureManager().bindTexture(achievementBg);
        GL11.glDisable(2896);
        drawTexturedModalRect(x, y, 96, 202, 160, 32);
        FontRenderer font = mcc$client().fontRenderer;
        if (permanentNotification) {
            font.drawSplitString(achievementDescription, x + 30, y + 7, 120, -1);
        } else {
            font.drawString(achievementTitle, x + 30, y + 7, -256);
            font.drawString(achievementDescription, x + 30, y + 18, -1);
        }
        RenderHelper.enableGUIStandardItemLighting();
        GL11.glDisable(2896);
        GL11.glEnable(32826);
        GL11.glEnable(2903);
        GL11.glEnable(2896);
        if (renderItem == null) renderItem = new RenderItem();
        renderItem.renderItemAndEffectIntoGUI(font, mcc$client().getTextureManager(), theAchievement.theItemStack, x + 8, y + 8);
        GL11.glDisable(2896);
        GL11.glDepthMask(true);
        GL11.glEnable(2929);
    }

    /** How far the window is above its place, in pixels, {@code progress} (0 to 1) into its time: it drops in and goes up again. */
    static int mcc$above(double progress) {
        double shown = progress * 2.0D;
        if (shown > 1.0D) shown = 2.0D - shown;
        double hidden = Math.max(0.0D, 1.0D - shown * 4.0D);
        hidden *= hidden;
        hidden *= hidden;
        return (int) (hidden * 36.0D);
    }

    private Minecraft mcc$client() {
        return mc != null ? mc : Minecraft.getMinecraft();
    }
}
