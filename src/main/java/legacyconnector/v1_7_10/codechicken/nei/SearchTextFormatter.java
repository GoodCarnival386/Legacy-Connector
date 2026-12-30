package legacyconnector.v1_7_10.codechicken.nei;

import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;

/** Shows a search text in the colours of its parts: a provider's words in the provider's colour, what separates and excludes words in grey and blue. */
public class SearchTextFormatter implements FormattedTextField.TextFormatter {
    protected final SearchTokenParser searchParser;

    public SearchTextFormatter(SearchTokenParser searchParser) {
        this.searchParser = searchParser;
    }

    @Override
    public String format(String text) {
        StringBuilder out = new StringBuilder();
        boolean start = true, quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') out.append(EnumChatFormatting.GOLD).append(c).append(EnumChatFormatting.RESET);
                else out.append(c);
                if (c == '"') quoted = false;
                continue;
            }
            if (c == ' ' || c == '|') {
                out.append(c == '|' ? EnumChatFormatting.GRAY : EnumChatFormatting.RESET).append(c).append(EnumChatFormatting.RESET);
                start = true;
            } else if (start && (c == '-' || c == '!')) {
                out.append(EnumChatFormatting.BLUE).append(c).append(EnumChatFormatting.RESET);
            } else {
                var provider = start ? searchParser.getProvider(c) : null;
                if (provider != null) out.append(provider.getHighlightedColor());
                start = false;
                quoted = c == '"' && text.indexOf('"', i + 1) >= 0;
                if (quoted) out.append(EnumChatFormatting.GOLD).append(c).append(EnumChatFormatting.RESET);
                else out.append(c);
            }
        }
        return out.toString();
    }
}
