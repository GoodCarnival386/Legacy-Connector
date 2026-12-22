package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.inventory.EnchantmentNames;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.neoforged.fml.util.ObfuscationReflectionHelper;

/** Client members of 1.14 and 1.15 that later versions removed or gave another type ({@code forward/1.15.2/mc-calls.tsv}, batch 21). */
public final class ClientMembers1152 {
    private ClientMembers1152() {}

    public static double horizonHeight(Level level) {
        return level instanceof ClientLevel client ? client.getLevelData().getHorizonHeight(client) : 63.0;
    }

    public static void setOverlayMessage(Gui gui, String text, boolean animate) {
        gui.setOverlayMessage(Component.literal(text), animate);
    }

    /** {@code EnchantmentNames.getRandomName(font, width)}, a plain string until 1.16. */
    public static String randomName(EnchantmentNames names, Font font, int width) {
        return names.getRandomName(font, width).getString();
    }

    public static boolean isProbablyModded(Minecraft minecraft) {
        return Minecraft.checkModStatus().shouldReportAsModified();
    }

    /** {@code categoryEntry.name}: the translated text of the category. */
    public static String categoryName(KeyBindsList.CategoryEntry entry) {
        Component name = ObfuscationReflectionHelper.getPrivateValue(KeyBindsList.CategoryEntry.class, entry, "name");
        return name == null ? "" : name.getString();
    }

    private static LegacyLocale1152 locale;

    /** {@code I18n.locale}: one object per loaded language, so a mod that compares it sees a language change. */
    public static synchronized LegacyLocale1152 locale() {
        Language language = Language.getInstance();
        if (locale == null || locale.language != language) locale = new LegacyLocale1152(language);
        return locale;
    }

    public static void startPlaying(MusicManager manager, LegacyMusic1152 music) {
        manager.startPlaying(music.music());
    }

    public static boolean isPlayingMusic(MusicManager manager, LegacyMusic1152 music) {
        return manager.isPlayingMusic(music.music());
    }
}
