package legacyconnector.v1_7_10.codechicken.nei;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** The few client helpers of NEI that mods' recipe handlers call. */
public class NEIClientUtils {
    public static boolean areStacksSameType(ItemStack a, ItemStack b) {
        return NEIServerUtils.areStacksSameType(a, b);
    }

    public static boolean areStacksSameTypeCrafting(ItemStack a, ItemStack b) {
        return NEIServerUtils.areStacksSameTypeCrafting(a, b);
    }

    /** The stack on the mouse (NEI read {@code inventory.getItemStack()}), not the one in the hand. */
    public static ItemStack getHeldItem() {
        var player = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$thePlayer(legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft());
        return player == null ? null : player.inventory.getItemStack();
    }

    /** The open container GUI of a legacy mod, null for any other screen. */
    public static legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer getGuiContainer() {
        if (net.minecraft.client.Minecraft.getInstance() == null) return null;
        var page = org.kylebeep.legacyconnector.compat.nei.RecipeScreen.current();
        if (page != null) return page;
        var screen = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$currentScreen(legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft());
        return screen instanceof legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer gui ? gui : null;
    }

    /** Sets the quantity and shows it in {@link LayoutManager#quantity}. */
    public static void setItemQuantity(int i) {
        NEIClientConfig.mcc$itemQuantity(i);
        if (LayoutManager.quantity != null) LayoutManager.quantity.setText(Integer.toString(i));
    }

    /** A line in the player's own chat. */
    public static void printChatMessage(legacyconnector.v1_7_10.net.minecraft.util.IChatComponent msg) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc != null && mc.gui != null) mc.gui.getChat().addMessage(msg.mcc$toModern());
    }

    public static void playClickSound() {
        if (net.minecraft.client.Minecraft.getInstance() != null) ClickSound.play();
    }

    /** Apart from the rest: the sound's type would have to load when a server verifies the class. */
    @net.neoforged.api.distmarker.OnlyIn(net.neoforged.api.distmarker.Dist.CLIENT)
    private static final class ClickSound {
        static void play() {
            net.minecraft.client.Minecraft.getInstance().getSoundManager().play(
                    net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    /** Whether the stack is a real item (not null, with an item): NEI's item list only holds those. */
    public static boolean isValidItem(ItemStack stack) {
        return stack != null && stack.getItem() != null;
    }

    /** A filled rectangle, also of parts of a pixel. */
    public static void drawRect(double x, double y, double w, double h, java.awt.Color color) {
        legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glDisable(3553);
        legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glEnable(3042);
        legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glBlendFunc(770, 771);
        legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glColor4f(color.getRed() / 255F, color.getGreen() / 255F, color.getBlue() / 255F, color.getAlpha() / 255F);
        var tess = legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator.mcc$get$instance();
        tess.startDrawingQuads();
        tess.addVertex(x, y + h, 0);
        tess.addVertex(x + w, y + h, 0);
        tess.addVertex(x + w, y, 0);
        tess.addVertex(x, y, 0);
        tess.draw();
        legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glColor4f(1, 1, 1, 1);
        legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glEnable(3553);
        legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glDisable(3042);
    }

    /** Whether a shift key is held (NEI: left or right shift; handlers show alternative recipes or amounts with it). */
    public static boolean shiftKey() {
        return legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen.isShiftKeyDown();
    }

    /** Whether a control key is held (the command key on macOS, as the game's own check). */
    public static boolean controlKey() {
        return legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen.isCtrlKeyDown();
    }

    /** Whether an alt key is held. */
    public static boolean altKey() {
        return net.minecraft.client.gui.screens.Screen.hasAltDown();
    }

    /** For each ingredient whether the stacks hold it; one item of a stack serves one ingredient, so the counts of {@code invStacks} go down. */
    public static java.util.List<legacyconnector.v1_7_10.codechicken.nei.recipe.GuiOverlayButton.ItemOverlayState> presenceOverlay(
            java.util.List<PositionedStack> ingredients, java.util.List<ItemStack> invStacks) {
        java.util.List<legacyconnector.v1_7_10.codechicken.nei.recipe.GuiOverlayButton.ItemOverlayState> states = new java.util.ArrayList<>();
        for (PositionedStack ingredient : ingredients) {
            boolean found = false;
            for (ItemStack stack : invStacks) {
                int size = ItemStack.mcc$get$stackSize(stack);
                if (size <= 0 || !ingredient.contains(stack)) continue;
                ItemStack.mcc$set$stackSize(stack, size - 1);
                found = true;
                break;
            }
            states.add(new legacyconnector.v1_7_10.codechicken.nei.recipe.GuiOverlayButton.ItemOverlayState(ingredient, found));
        }
        return states;
    }

    /** Copies of the stacks in the GUI's slots the player may take from and put the same item into (so not a crafting result). */
    public static java.util.List<ItemStack> mcc$takeable(legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer gui) {
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
        if (gui == null || gui.inventorySlots == null) return stacks;
        var player = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$thePlayer(legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft());
        for (Object o : gui.inventorySlots.inventorySlots) {
            var slot = (legacyconnector.v1_7_10.net.minecraft.inventory.Slot) o;
            ItemStack stack = slot == null ? null : slot.getStack();
            if (stack != null && ItemStack.mcc$get$stackSize(stack) > 0 && slot.isItemValid(stack) && slot.canTakeStack(player)) stacks.add(stack.copy());
        }
        return stacks;
    }

    /** NEI's own text ({@code nei.<key>}), from a mod's language file or ours; the key itself when neither has it. */
    public static String translate(String key, Object... params) {
        var language = net.minecraft.locale.Language.getInstance();
        for (String full : new String[] {"nei." + key, "legacyconnector.nei." + key}) {
            if (language.has(full)) return params.length == 0 ? language.getOrDefault(full) : String.format(language.getOrDefault(full), params);
        }
        return key;
    }

    private static java.text.DecimalFormat numbers(String pattern) {
        java.text.DecimalFormat format = pattern == null ? new java.text.DecimalFormat() : new java.text.DecimalFormat(pattern);
        format.setRoundingMode(java.math.RoundingMode.HALF_UP);
        return format;
    }

    /** 0.125 as "12.5%". */
    public static String formatChance(float chance) {
        return numbers("##0.##%").format(chance);
    }

    /** A number, as "1,000". */
    public static String formatNumber(Number number) {
        return grouped(number);
    }

    /** An amount for the corner of a slot: up to 9999 as it is, more as "12k"; fluids with their unit. */
    public static String formatSlotAmount(long amount, boolean fluid) {
        String text = amount < 10000 ? Long.toString(amount) : legacyconnector.v1_7_10.codechicken.nei.util.ReadableNumberConverter.INSTANCE.toWideReadableForm(amount);
        return fluid ? text + "L" : text;
    }

    /** An amount of fluid, as "1,000 L". */
    public static String formatFluid(Number amount) {
        return grouped(amount) + " L";
    }

    private static String grouped(Number amount) {
        java.text.DecimalFormat format = numbers(null);
        format.setGroupingUsed(true);
        format.setMaximumFractionDigits(2);
        java.text.DecimalFormatSymbols symbols = format.getDecimalFormatSymbols();
        symbols.setGroupingSeparator(',');
        format.setDecimalFormatSymbols(symbols);
        return format.format(amount);
    }

    /** The text cut to the width, with dots for the rest. */
    public static String cropText(legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer font, String text, int width) {
        if (font.getStringWidth(text) <= width) return text;
        int dots = font.getStringWidth("...");
        return dots > width ? "..." : font.trimStringToWidth(text, width - dots) + "...";
    }

    /** Where in a rectangle a text sits: -1, 0 or 1 in each direction. */
    public static class Alignment {
        public static final Alignment TopLeft = new Alignment(-1, -1), TopCenter = new Alignment(0, -1), TopRight = new Alignment(1, -1);
        public static final Alignment CenterLeft = new Alignment(-1, 0), Center = new Alignment(0, 0), CenterRight = new Alignment(1, 0);
        public static final Alignment BottomLeft = new Alignment(-1, 1), BottomCenter = new Alignment(0, 1), BottomRight = new Alignment(1, 1);

        public final int x;
        public final int y;

        public Alignment(int x, int y) {
            this.x = x;
            this.y = y;
        }

        /** Where a text of that length begins, along one direction. */
        static double mcc$start(int from, int size, int align, int length, double scale) {
            float half = size / 2F;
            return Math.ceil(from + half + half * align - length / 2F * (align + 1) * scale);
        }
    }

    /** Runs drawing that is flat: no light, no depth. */
    public static void gl2DRenderContext(Runnable drawing) {
        boolean lighting = legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glGetBoolean(2896), depth = legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glGetBoolean(2929),
                alpha = legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glGetBoolean(3008);
        legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glDisable(2896);
        legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glEnable(3008);
        legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glDisable(2929);
        try {
            drawing.run();
        } finally {
            if (lighting) legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glEnable(2896);
            if (depth) legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glEnable(2929);
            if (!alpha) legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glDisable(3008);
        }
    }

    public static void drawNEIOverlayText(String text, int x, int y) {
        drawNEIOverlayText(text, new legacyconnector.v1_7_10.codechicken.lib.vec.Rectangle4i(x, y, 16, 16), 0.5F, 0xFDD835, false, Alignment.TopLeft);
    }

    /** A small text in a rectangle, at least one screen pixel to a pixel of the font. */
    public static void drawNEIOverlayText(String text, legacyconnector.v1_7_10.codechicken.lib.vec.Rectangle4i rect, float scale, int color, boolean shadow,
                                          Alignment alignment) {
        var font = legacyconnector.v1_7_10.codechicken.lib.gui.GuiDraw.fontRenderer;
        float pixel = (float) (1 / net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale());
        double size = Math.max(pixel, Math.max(scale, 1F) * (font.getUnicodeFlag() ? 0.75F : 0.5F));
        double x = Alignment.mcc$start(rect.x, rect.w, alignment.x, font.getStringWidth(text), size);
        double y = Alignment.mcc$start(rect.y, rect.h, alignment.y, font.FONT_HEIGHT, size);
        gl2DRenderContext(() -> {
            legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glPushMatrix();
            legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glTranslated(x, y, 0);
            legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glScaled(size, size, 1);
            font.drawString(text, 0, 0, color, shadow);
            legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glPopMatrix();
        });
    }
}
