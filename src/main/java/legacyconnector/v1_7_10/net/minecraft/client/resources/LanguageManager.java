package legacyconnector.v1_7_10.net.minecraft.client.resources;

import java.util.Locale;
import java.util.SortedSet;
import java.util.TreeSet;

/** The language the game runs in, as legacy code asks for it (the modern game's current language). */
public class LanguageManager implements IResourceManagerReloadListener {
    /** The translations of the current language over English ones, as 1.7.10's I18n read them. */
    protected static final legacyconnector.v1_7_10.net.minecraft.client.resources.Locale currentLocale = new legacyconnector.v1_7_10.net.minecraft.client.resources.Locale();

    /** Reloads {@link #currentLocale}: English, then the current language over it. */
    @Override
    public void onResourceManagerReload(IResourceManager manager) {
        java.util.List<String> languages = new java.util.ArrayList<>();
        languages.add("en_US");
        String current = getCurrentLanguage().getLanguageCode();
        if (!"en_US".equals(current)) languages.add(current);
        currentLocale.loadLocaleDataFiles(manager, languages);
    }

    /** The modern language manager; its own class, for a dedicated server verifies the outer one. */
    private static final class Client {
        static net.minecraft.client.resources.language.LanguageManager modern() {
            var game = net.minecraft.client.Minecraft.getInstance();
            return game == null ? null : game.getLanguageManager();
        }

        static Language of(String selected, net.minecraft.client.resources.language.LanguageInfo info) {
            return info == null ? plain(selected) : new Language(plain(selected).getLanguageCode(), info.region(), info.name(), info.bidirectional());
        }

        static Language current() {
            var m = modern();
            if (m != null) return of(m.getSelected(), m.getLanguage(m.getSelected()));
            // mods load before the modern client has its language manager; 1.7.10's was there first
            var game = net.minecraft.client.Minecraft.getInstance();
            if (game == null || game.options == null || game.options.languageCode == null) return null;
            return of(game.options.languageCode, org.kylebeep.legacyconnector.core.client.EarlyLanguages.all().get(game.options.languageCode));
        }

        static void select(String code) {
            org.kylebeep.legacyconnector.core.client.EarlyLanguages.select(code);
        }

        static void all(SortedSet<Language> into) {
            org.kylebeep.legacyconnector.core.client.EarlyLanguages.all().forEach((code, info) -> into.add(of(code, info)));
        }
    }

    /** 1.7.10 wrote the country in capitals ({@code en_US}). */
    private static Language plain(String selected) {
        String[] parts = selected.split("_", 2);
        String country = parts.length == 2 ? parts[1].toUpperCase(Locale.ROOT) : "";
        return new Language(parts.length == 2 ? parts[0].toLowerCase(Locale.ROOT) + "_" + country : selected, country, parts[0], false);
    }

    public Language getCurrentLanguage() {
        try {
            Language now = Client.current();
            if (now != null) return now;
        } catch (RuntimeException | LinkageError e) {
            // not on a client
        }
        return plain("en_us");
    }

    /** The game takes it with the next reload of its resources, as 1.7.10. */
    public void setCurrentLanguage(Language language) {
        if (language != null) Client.select(language.getLanguageCode().toLowerCase(Locale.ROOT));
    }

    /** Whether the font has to use the unicode pages (the player forced it; the modern font has the other letters itself). */
    public boolean isCurrentLocaleUnicode() {
        var game = net.minecraft.client.Minecraft.getInstance();
        return game != null && game.options != null && game.options.forceUnicodeFont().get();
    }

    public boolean isCurrentLanguageBidirectional() {
        return getCurrentLanguage().isBidirectional();
    }

    public SortedSet<Language> getLanguages() {
        SortedSet<Language> set = new TreeSet<>();
        Client.all(set);
        if (set.isEmpty()) set.add(getCurrentLanguage());
        return set;
    }
}
