package legacyconnector.v1_7_10.codechicken.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import org.junit.jupiter.api.Test;

/** A search box in colours: the colours change nothing of the text and stay where they belong when the box shows a part of it. */
class FormattedText1710Test {
    private static FormattedTextField field(String text, FormattedTextField.TextFormatter formatter) {
        FormattedTextField field = new FormattedTextField(null, 0, 0, 100, 10);
        field.setFormatter(formatter);
        field.setText(text);
        return field;
    }

    @Test
    void aPartKeepsItsColour() {
        FormattedTextField field = field("iron", text -> "\u00a7a" + text);
        assertEquals("iron", field.getText());
        assertEquals("on", EnumChatFormatting.getTextWithoutFormattingCodes(field.mcc$shown(2, 4)));
        assertEquals("\u00a7aon", field.mcc$shown(2, 4));
        assertEquals("iron", EnumChatFormatting.getTextWithoutFormattingCodes(field.mcc$shown(0, 4)));
    }

    @Test
    void aFormatterThatChangesTheTextIsIgnored() {
        assertEquals("iron", field("iron", text -> text + "!").mcc$shown(0, 4));
        assertEquals("iron", field("iron", FormattedTextField.TextFormatter.DEFAULT).mcc$shown(0, 4));
        assertEquals("", field("", FormattedTextField.TextFormatter.DEFAULT).mcc$shown(0, 0));
    }

    @Test
    void searchWordsTakeTheirProvidersColour() {
        var mod = new SearchField.SearchParserProvider('@', "modName", EnumChatFormatting.LIGHT_PURPLE, pattern -> null) {
            @Override
            public SearchTokenParser.SearchMode getSearchMode() {
                return SearchTokenParser.SearchMode.PREFIX; // the player's setting
            }
        };
        var formatter = new SearchTextFormatter(new SearchTokenParser(List.of(mod)));
        String text = "-iron|@gregtech \"a b\" x@y", shown = formatter.format(text);
        assertEquals(text, EnumChatFormatting.getTextWithoutFormattingCodes(shown));
        assertEquals(1, shown.split(EnumChatFormatting.LIGHT_PURPLE + "@", -1).length - 1);
    }
}
