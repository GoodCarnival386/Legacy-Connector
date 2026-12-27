package org.kylebeep.legacyconnector.v1_7_10.client;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;
import java.util.function.Supplier;
import javax.imageio.ImageIO;

/**
 * Vanilla 1.7.10 GUI sheets that no longer exist, rebuilt from their modern sprites at the legacy layout so legacy screens
 * that bind them draw real art instead of the missing texture: {@code textures/gui/achievement/achievement_background.png}
 * (Thaumcraft's "Research Completed" popup draws its toast from it), and {@code textures/gui/book.png} with its page arrows
 * (served as {@code textures/gui/legacy_book.png}; modern vanilla moved the arrows to sprites, and Witchery's books draw their
 * page-turn buttons from the sheet), and 1.12's toast sheet {@code textures/gui/toasts.png}. The title logo is also split back into its two classic strips under a separate location, so the
 * modern title screen keeps its horizontal logo.
 */
public final class LegacyGuiTextures {
    private LegacyGuiTextures() {
    }

    public static void contribute(Map<String, Supplier<byte[]>> out) {
        try {
            byte[] source = LegacySprites.modTexture("minecraft", "textures/gui/title/minecraft.png");
            if (source != null) {
                BufferedImage logo = ImageIO.read(new ByteArrayInputStream(source));
                if (logo != null) {
                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                    ImageIO.write(titleSheet(logo), "png", bytes);
                    byte[] png = bytes.toByteArray();
                    out.put("assets/minecraft/" + TITLE, () -> png);
                }
            }
        } catch (IOException | RuntimeException e) {
            // a missing title texture keeps the missing texture
        }
        containerSheets(out);
        try {
            BufferedImage sheet = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = sheet.createGraphics();
            // the achievement frames (normal and special) at (0, 202) and (26, 202), the toast at (96, 202)
            draw(g, "textures/gui/sprites/advancements/task_frame_obtained.png", 0, 202);
            draw(g, "textures/gui/sprites/advancements/challenge_frame_obtained.png", 26, 202);
            draw(g, "textures/gui/sprites/toast/advancement.png", 96, 202);
            g.dispose();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(sheet, "png", bytes);
            byte[] png = bytes.toByteArray();
            out.put("assets/minecraft/textures/gui/achievement/achievement_background.png", () -> png);
        } catch (IOException | RuntimeException e) {
            // legacy screens keep the missing texture
        }
        toasts(out);
        try {
            BufferedImage sheet = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = sheet.createGraphics();
            draw(g, "textures/gui/book.png", 0, 0);
            // 1.7.10's GuiScreenBook buttons: forward at (0, 192), backward at (0, 205), highlighted 23 px to the right
            draw(g, "textures/gui/sprites/widget/page_forward.png", 0, 192);
            draw(g, "textures/gui/sprites/widget/page_forward_highlighted.png", 23, 192);
            draw(g, "textures/gui/sprites/widget/page_backward.png", 0, 205);
            draw(g, "textures/gui/sprites/widget/page_backward_highlighted.png", 23, 205);
            g.dispose();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(sheet, "png", bytes);
            byte[] png = bytes.toByteArray();
            out.put("assets/minecraft/" + BOOK, () -> png);
        } catch (IOException | RuntimeException e) {
            // legacy books keep the modern sheet, without arrows
        }
    }

    /**
     * Container sheets that vanilla 1.20.2 cut the animated parts out of (they became GUI sprites), put back at their 1.7.10 positions
     * so legacy machines that bind the vanilla sheet by path and blit the flame, arrow or bubbles from it (IC2 Classic's Iron Furnace
     * draws its burn and progress meters from {@code textures/gui/container/furnace.png}) show them. The background region is untouched.
     */
    static void containerSheets(Map<String, Supplier<byte[]>> out) {
        containerSheets(out, LegacySprites::vanillaTexture);
        try {
            BufferedImage window = read("textures/gui/container/villager.png");
            if (window != null) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                ImageIO.write(tradingSheet(window, read("textures/gui/sprites/container/villager/out_of_stock.png"),
                        read("textures/gui/sprites/recipe_book/page_forward.png"), read("textures/gui/sprites/recipe_book/page_forward_highlighted.png"),
                        read("textures/gui/sprites/recipe_book/page_backward.png"), read("textures/gui/sprites/recipe_book/page_backward_highlighted.png")), "png", bytes);
                byte[] png = bytes.toByteArray();
                out.put("assets/minecraft/" + TRADING, () -> png);
            }
        } catch (IOException | RuntimeException e) {
            // trading windows of mods show the missing texture
        }
    }

    /**
     * The trading window up to 1.13.2: 176x166 on a 256x256 sheet, one trade at a time with an arrow button on each side, the trade shown above the slots
     * that are paid into. Since 1.14 the sheet is 512x256 and starts with the list of trades, 100 pixels wide; a mod's trader that blits the old
     * coordinates from it draws the whole new window squeezed to half its width.
     */
    static BufferedImage tradingSheet(BufferedImage window, BufferedImage outOfStock, BufferedImage next, BufferedImage nextOver, BufferedImage back, BufferedImage backOver) {
        BufferedImage sheet = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        g.setComposite(java.awt.AlphaComposite.Src);
        copy(g, window, 0, 0, 4, 166, 0, 0);          // the left border, then what lies right of the list
        copy(g, window, 104, 0, 172, 166, 4, 0);
        java.awt.Color panel = new java.awt.Color(window.getRGB(110, 20), true);
        g.setColor(panel);
        g.fillRect(4, 18, 168, 64);
        copy(g, window, 130, 31, 116, 30, 30, 47);    // the slots, 16 pixels lower than today
        copy(g, window, 184, 36, 27, 18, 84, 22);     // the second arrow, between the items of the trade shown
        g.setComposite(java.awt.AlphaComposite.SrcOver);
        if (outOfStock != null) g.drawImage(outOfStock, 212, 0, null);
        arrow(g, next, nextOver, 0);
        arrow(g, back, backOver, 19);
        g.dispose();
        return sheet;
    }

    /** A 12x19 arrow button at its three places beside each other: as it is, under the mouse, and (darkened) when there is no further trade. */
    private static void arrow(Graphics2D g, BufferedImage normal, BufferedImage over, int y) {
        if (normal == null) return;
        g.drawImage(normal, 176, y + 1, null);
        g.drawImage(over == null ? normal : over, 188, y + 1, null);
        BufferedImage dark = new BufferedImage(normal.getWidth(), normal.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int py = 0; py < normal.getHeight(); py++) {
            for (int px = 0; px < normal.getWidth(); px++) {
                int c = normal.getRGB(px, py);
                dark.setRGB(px, py, c & 0xFF000000 | (c >> 1 & 0x7F7F7F));
            }
        }
        g.drawImage(dark, 200, y + 1, null);
    }

    private static void copy(Graphics2D g, BufferedImage from, int sx, int sy, int w, int h, int x, int y) {
        g.drawImage(from, x, y, x + w, y + h, sx, sy, sx + w, sy + h, null);
    }

    private static BufferedImage read(String path) throws IOException {
        byte[] png = LegacySprites.vanillaTexture(path);
        return png == null ? null : ImageIO.read(new ByteArrayInputStream(png));
    }

    /** @param vanilla the modern game's texture at a path, or null */
    static void containerSheets(Map<String, Supplier<byte[]>> out, java.util.function.Function<String, byte[]> vanilla) {
        compose(out, vanilla, FURNACE, "textures/gui/container/furnace.png",
                "textures/gui/sprites/container/furnace/lit_progress.png", 176, 0,
                "textures/gui/sprites/container/furnace/burn_progress.png", 176, 14);
        compose(out, vanilla, BREWING, "textures/gui/container/brewing_stand.png",
                "textures/gui/sprites/container/brewing_stand/brew_progress.png", 176, 0,
                "textures/gui/sprites/container/brewing_stand/bubbles.png", 185, 0,
                "textures/gui/sprites/container/brewing_stand/fuel_length.png", 176, 29); // 1.12
        // the name field with and without an item, and the crossed out arrow (GuiRepair); the modern sheet has a red placeholder in the field's place
        compose(out, vanilla, ANVIL, "textures/gui/container/anvil.png",
                "textures/gui/sprites/container/anvil/text_field.png", 0, 166,
                "textures/gui/sprites/container/anvil/text_field_disabled.png", 0, 182,
                "textures/gui/sprites/container/anvil/error.png", 176, 0);
        // the three rows (GuiEnchantment), and 1.8's level numbers
        compose(out, vanilla, ENCHANTING, "textures/gui/container/enchanting_table.png",
                "textures/gui/sprites/container/enchanting_table/enchantment_slot.png", 0, 166,
                "textures/gui/sprites/container/enchanting_table/enchantment_slot_disabled.png", 0, 185,
                "textures/gui/sprites/container/enchanting_table/enchantment_slot_highlighted.png", 0, 204,
                "textures/gui/sprites/container/enchanting_table/level_1.png", 0, 223,
                "textures/gui/sprites/container/enchanting_table/level_2.png", 16, 223,
                "textures/gui/sprites/container/enchanting_table/level_3.png", 32, 223,
                "textures/gui/sprites/container/enchanting_table/level_1_disabled.png", 0, 239,
                "textures/gui/sprites/container/enchanting_table/level_2_disabled.png", 16, 239,
                "textures/gui/sprites/container/enchanting_table/level_3_disabled.png", 32, 239);
        // the chest's slots and those of the horse's gear (GuiScreenHorseInventory)
        compose(out, vanilla, HORSE, "textures/gui/container/horse.png",
                "textures/gui/sprites/container/horse/chest_slots.png", 0, 166,
                "textures/gui/sprites/container/horse/armor_slot.png", 0, 220,
                "textures/gui/sprites/container/horse/saddle_slot.png", 18, 220,
                "textures/gui/sprites/container/horse/llama_armor_slot.png", 36, 220);
        // the buttons and the marks on them (GuiBeacon.Button, ConfirmButton, CancelButton)
        compose(out, vanilla, BEACON, "textures/gui/container/beacon.png",
                "textures/gui/sprites/container/beacon/button.png", 0, 219,
                "textures/gui/sprites/container/beacon/button_selected.png", 22, 219,
                "textures/gui/sprites/container/beacon/button_disabled.png", 44, 219,
                "textures/gui/sprites/container/beacon/button_highlighted.png", 66, 219,
                "textures/gui/sprites/container/beacon/confirm.png", 90, 220,
                "textures/gui/sprites/container/beacon/cancel.png", 112, 220);
    }

    private static void compose(Map<String, Supplier<byte[]>> out, java.util.function.Function<String, byte[]> vanilla, String target, String base, Object... sprites) {
        try {
            BufferedImage sheet = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = sheet.createGraphics();
            draw(g, vanilla.apply(base), 0, 0);
            for (int i = 0; i < sprites.length; i += 3) draw(g, vanilla.apply((String) sprites[i]), (Integer) sprites[i + 1], (Integer) sprites[i + 2]);
            g.dispose();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(sheet, "png", bytes);
            byte[] png = bytes.toByteArray();
            out.put("assets/minecraft/" + target, () -> png);
        } catch (IOException | RuntimeException e) {
            // the machine keeps the modern sheet, without the animated parts
        }
    }

    static final String FURNACE = "textures/gui/legacy_furnace.png";
    /** The one-trade window of 1.7.10 to 1.13.2 ({@code textures/gui/container/villager.png} then). */
    static final String TRADING = "textures/gui/legacy_villager.png";
    static final String BREWING = "textures/gui/legacy_brewing_stand.png";
    static final String ANVIL = "textures/gui/legacy_anvil.png";
    static final String ENCHANTING = "textures/gui/legacy_enchanting_table.png";
    static final String HORSE = "textures/gui/legacy_horse.png";
    static final String BEACON = "textures/gui/legacy_beacon.png";

    /** 1.12's toast sheet, rebuilt from the modern toast sprites (also contributed by the 1.12.2 asset pack). */
    public static void toasts(Map<String, Supplier<byte[]>> out) {
        try {
            // 1.12's toast sheet (IToast.TEXTURE_TOASTS): backgrounds of 160x32 for advancement, recipe, system and tutorial toasts at
            // y 0, 32, 64 and 96, the tutorial icons (20x20) from (176, 0); every legacy toast, mods' own included, draws from it
            BufferedImage sheet = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = sheet.createGraphics();
            draw(g, "textures/gui/sprites/toast/advancement.png", 0, 0);
            draw(g, "textures/gui/sprites/toast/recipe.png", 0, 32);
            // the system row is the advancement frame too: every legacy toast shows as the modern advancement toast
            draw(g, "textures/gui/sprites/toast/advancement.png", 0, 64);
            draw(g, "textures/gui/sprites/toast/tutorial.png", 0, 96);
            draw(g, "textures/gui/sprites/toast/movement_keys.png", 176, 0);
            draw(g, "textures/gui/sprites/toast/mouse.png", 196, 0);
            draw(g, "textures/gui/sprites/toast/tree.png", 216, 0);
            draw(g, "textures/gui/sprites/toast/recipe_book.png", 176, 20);
            draw(g, "textures/gui/sprites/toast/wooden_planks.png", 196, 20);
            g.dispose();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(sheet, "png", bytes);
            byte[] png = bytes.toByteArray();
            out.put("assets/minecraft/textures/gui/toasts.png", () -> png);
        } catch (IOException | RuntimeException e) {
            // legacy toasts keep the missing texture
        }
    }
    /** The rebuilt 1.7.10 book sheet ({@link TextureLocations} sends {@code textures/gui/book.png} here). */
    static final String BOOK = "textures/gui/legacy_book.png";

    /** A separate location because modern screens still use the horizontal title texture. */
    static final String TITLE = "textures/gui/title/legacy_minecraft.png";

    /** The classic title has two strips at (0, 0) and (0, 45); the modern logo is one horizontal strip. */
    static BufferedImage titleSheet(BufferedImage logo) {
        // A mod or pack may already supply the old square sheet, including a high-resolution copy.
        if (logo.getWidth() == logo.getHeight()) return logo;
        BufferedImage strip = new BufferedImage(274, 44, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = strip.createGraphics();
        // LogoRenderer draws the top 44 rows of the modern 256x64 layout, also shipped at 4x resolution.
        g.drawImage(logo, 0, 0, 274, 44, 0, 0, logo.getWidth(), logo.getHeight() * 44 / 64, null);
        g.dispose();
        BufferedImage sheet = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        g = sheet.createGraphics();
        g.drawImage(strip, 0, 0, 155, 44, 0, 0, 155, 44, null);
        g.drawImage(strip, 0, 45, 119, 89, 155, 0, 274, 44, null);
        g.dispose();
        return sheet;
    }

    private static void draw(Graphics2D g, String path, int x, int y) throws IOException {
        draw(g, LegacySprites.vanillaTexture(path), x, y);
    }

    private static void draw(Graphics2D g, byte[] png, int x, int y) throws IOException {
        if (png == null) return;
        g.drawImage(ImageIO.read(new ByteArrayInputStream(png)), x, y, null);
    }
}
