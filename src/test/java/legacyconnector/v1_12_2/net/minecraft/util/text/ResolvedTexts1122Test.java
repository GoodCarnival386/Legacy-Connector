package legacyconnector.v1_12_2.net.minecraft.util.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Scores, selectors and keys keep their kind through 1.12.2's text JSON, so that the server or the client can still fill them in. */
class ResolvedTexts1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void whatIsFilledInLaterIsReadAsThat() {
        var text = ITextComponent.Serializer.jsonToComponent("[\"\",{\"score\":{\"name\":\"*\",\"objective\":\"kills\"}},{\"selector\":\"@p\"},{\"keybind\":\"key.jump\"}]");
        var score = assertInstanceOf(TextComponentScore.class, text.getSiblings().get(0));
        assertEquals("*", score.getName());
        assertEquals("kills", score.getObjective());
        assertEquals("", score.getUnformattedComponentText());
        assertEquals("@p", assertInstanceOf(TextComponentSelector.class, text.getSiblings().get(1)).getSelector());
        assertEquals("key.jump", assertInstanceOf(TextComponentKeybind.class, text.getSiblings().get(2)).getKeybind());
        assertEquals(text, ITextComponent.Serializer.jsonToComponent(ITextComponent.Serializer.componentToJson(text)));
    }

    @Test
    void aFoundScoreIsWrittenWithIt() {
        var score = new TextComponentScore("Steve", "kills");
        score.setValue("7");
        assertEquals("{\"score\":{\"name\":\"Steve\",\"objective\":\"kills\",\"value\":\"7\"}}", ITextComponent.Serializer.componentToJson(score));
        assertEquals("7", ITextComponent.Serializer.jsonToComponent(ITextComponent.Serializer.componentToJson(score)).getUnformattedComponentText());
    }

    @Test
    void aScoreNeedsBothNames() {
        assertThrows(com.google.gson.JsonParseException.class, () -> ITextComponent.Serializer.jsonToComponent("{\"score\":{\"name\":\"Steve\"}}"));
    }
}
