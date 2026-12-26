package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.network.chat.FilterMask;
import net.minecraft.server.network.FilteredText;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The tag a mod's paper gets when it is written like a book: every page, and a filtered text beside it where there is one. */
class BookPages1201Test {
    @BeforeAll
    static void bootstrap() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void thePagesAreWrittenAsTheOldServerDid() {
        List<FilteredText> pages = List.of(FilteredText.passThrough("one"), new FilteredText("two", FilterMask.FULLY_FILTERED));
        assertEquals("{filtered_pages:{1:\"<>\"},pages:[\"<one>\",\"<two>\"]}", BookPages1201.tags(pages, s -> "<" + s + ">", false).toString());
        assertEquals("{pages:[\"one\",\"\"]}", BookPages1201.tags(pages, s -> s, true).toString());
    }
}
