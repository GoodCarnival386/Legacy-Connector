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

    private static net.minecraft.client.resources.language.LanguageManager modern() {
        var game = net.minecraft.client.Minecraft.getInstance();
        return game == null ? null : game.getLanguageManager();
    }

    /** 1.7.10 wrote the country in capitals ({@code en_US}). */
    private static Language of(String selected, net.minecraft.client.resources.language.LanguageInfo info) {
        String[] parts = selected.split("_", 2);
        String country = parts.length == 2 ? parts[1].toUpperCase(Locale.ROOT) : "";
        String code = parts.length == 2 ? parts[0].toLowerCase(Locale.ROOT) + "_" + country : selected;
        return info == null ? new Language(code, country, parts[0], false) : new Language(code, info.region(), info.name(), info.bidirectional());
    }

    public Language getCurrentLanguage() {
        try {
            var m = modern();
            if (m != null) return of(m.getSelected(), m.getLanguage(m.getSelected()));
            // mods load before the modern client has its language manager; 1.7.10's was there first
            var game = net.minecraft.client.Minecraft.getInstance();
            if (game != null && game.options != null && game.options.languageCode != null) return of(game.options.languageCode, null);
        } catch (RuntimeException | LinkageError e) {
            // not on a client
        }
        return of("en_us", null);
    }

    /** The game takes it with the next reload of its resources, as 1.7.10. */
    public void setCurrentLanguage(Language language) {
        var m = modern();
        if (language != null && m != null) m.setSelected(language.getLanguageCode().toLowerCase(Locale.ROOT));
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
        var m = modern();
        if (m != null) m.getLanguages().forEach((code, info) -> set.add(of(code, info)));
        if (set.isEmpty()) set.add(getCurrentLanguage());
        return set;
    }
}
