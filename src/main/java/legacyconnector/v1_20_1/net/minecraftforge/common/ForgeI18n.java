package legacyconnector.v1_20_1.net.minecraftforge.common;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;

/** Forge 1.20.1's translation helper (the loading screen's language lookups). */
public final class ForgeI18n {
    private static final java.util.regex.Pattern MESSAGE_FORMAT = java.util.regex.Pattern.compile("\\{\\d+[,}]");

    private ForgeI18n() {}

    public static String getPattern(String translationKey) {
        return Language.getInstance().getOrDefault(translationKey);
    }

    public static String parseMessage(String i18nMessage, Object... args) {
        String pattern = getPattern(i18nMessage);
        return args.length == 0 ? pattern : parseFormat(pattern, args);
    }

    public static String parseFormat(String format, Object... args) {
        try {
            // Forge's texts, and those mods wrote for this helper, have Java's message format ({0}, {0,choice,...}); NeoForge's reader takes both kinds
            return MESSAGE_FORMAT.matcher(format).find() ? net.neoforged.fml.i18n.FMLTranslations.parseFormat(format, args) : String.format(format, args);
        } catch (IllegalArgumentException e) {
            return format;
        }
    }

    public static String stripControlCodes(String value) {
        return net.minecraft.ChatFormatting.stripFormatting(value);
    }

    public static void loadLanguageData() {
    }
}
