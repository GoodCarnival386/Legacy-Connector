package legacyconnector.v1_7_10.codechicken.nei;

import legacyconnector.v1_7_10.codechicken.nei.api.ItemFilter;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.resources.Language;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * GTNH NEI's search text as a filter: words separated by spaces must all match, {@code |} separates alternatives, {@code -} or {@code !} before a
 * word excludes, quotes keep spaces, and a provider's prefix gives the word to that provider. The recipe viewer searches by rules of its own; mods ask
 * this one to filter their own screens.
 */
public class SearchTokenParser {
    public enum SearchMode {
        ALWAYS, PREFIX, NEVER;

        public static SearchMode fromInt(int value) {
            return value == 0 ? ALWAYS : value == 1 ? PREFIX : NEVER;
        }
    }

    public interface ISearchParserProvider {
        ItemFilter getFilter(String searchText);

        static List<Language> getAllLanguages() {
            return new ArrayList<>(Minecraft.getMinecraft().getLanguageManager().getLanguages());
        }

        default List<Language> getMatchingLanguages() {
            return getAllLanguages();
        }

        char getPrefix();

        EnumChatFormatting getHighlightedColor();

        default SearchMode getSearchMode() {
            return SearchMode.fromInt(NEIClientConfig.getIntSetting("inventory.search." + getName() + "SearchMode"));
        }

        default String getName() {
            return String.valueOf(getPrefix());
        }
    }

    protected final List<ISearchParserProvider> searchProviders;

    public SearchTokenParser(List<ISearchParserProvider> providers) {
        searchProviders = new CopyOnWriteArrayList<>(providers);
    }

    public SearchTokenParser() {
        this(List.of());
    }

    public void addProvider(ISearchParserProvider provider) {
        searchProviders.add(provider);
    }

    /** Filters are made anew for each text, so there is nothing to forget. */
    public void clearCache() {
    }

    public List<ISearchParserProvider> getProviders() {
        return searchProviders;
    }

    /** Prefixes keep the characters their providers chose. */
    public char getRedefinedPrefix(char prefix) {
        return prefix;
    }

    public ISearchParserProvider getProvider(char prefix) {
        for (ISearchParserProvider p : searchProviders) if (p.getSearchMode() == SearchMode.PREFIX && p.getPrefix() == prefix) return p;
        return null;
    }

    public List<ItemFilter> getAlwaysProvidersFilters(String text) {
        List<ItemFilter> out = new ArrayList<>();
        for (ISearchParserProvider p : searchProviders) {
            if (p.getSearchMode() != SearchMode.ALWAYS) continue;
            ItemFilter filter = p.getFilter(text);
            if (filter != null) out.add(filter);
        }
        return out;
    }

    public ItemFilter getFilter(String text) {
        return getFilter(text, false);
    }

    /** @param plain prefixes are part of the word */
    public ItemFilter getFilter(String text, boolean plain) {
        String search = text == null ? "" : EnumChatFormatting.getTextWithoutFormattingCodes(text).toLowerCase(Locale.ROOT);
        List<ItemFilter> alternatives = new ArrayList<>();
        for (String part : split(search, '|')) {
            List<ItemFilter> all = new ArrayList<>();
            for (String word : split(part, ' ')) {
                ItemFilter filter = word(word, plain);
                if (filter != null) all.add(filter);
            }
            if (!all.isEmpty()) alternatives.add(new ItemList.AllMultiItemFilter(all));
        }
        if (alternatives.isEmpty()) return new ItemList.EverythingItemFilter();
        return alternatives.size() == 1 ? alternatives.get(0) : item -> {
            for (ItemFilter f : alternatives) if (f.matches(item)) return true;
            return false;
        };
    }

    private ItemFilter word(String word, boolean plain) {
        boolean exclude = word.startsWith("-") || word.startsWith("!");
        if (exclude) word = word.substring(1);
        ISearchParserProvider named = plain || word.isEmpty() ? null : getProvider(word.charAt(0));
        if (named != null) word = word.substring(1);
        if (word.length() > 1 && word.startsWith("\"") && word.endsWith("\"")) word = word.substring(1, word.length() - 1);
        if (word.isEmpty()) return null;
        ItemFilter filter;
        if (named != null) {
            filter = named.getFilter(word);
        } else {
            List<ItemFilter> any = getAlwaysProvidersFilters(word);
            java.util.regex.Pattern pattern = SearchField.getPattern(word);
            if (pattern != null) any.add(new ItemList.PatternItemFilter(pattern));
            filter = item -> {
                for (ItemFilter f : any) if (f.matches(item)) return true;
                return false;
            };
        }
        if (filter == null) return null;
        return exclude ? new ItemList.NegatedItemFilter(filter) : filter;
    }

    /** The non-empty parts between the separators that are not inside quotes. */
    static List<String> split(String text, char separator) {
        List<String> out = new ArrayList<>();
        boolean quoted = false;
        int start = 0;
        for (int i = 0; i <= text.length(); i++) {
            boolean end = i == text.length();
            if (!end && text.charAt(i) == '"') quoted = !quoted;
            // a quote without its other half is a character like any other
            if (!end && (quoted && text.indexOf('"', i + 1) >= 0 || text.charAt(i) != separator)) continue;
            String part = text.substring(start, i).trim();
            if (!part.isEmpty()) out.add(part);
            start = i + 1;
        }
        return out;
    }
}
