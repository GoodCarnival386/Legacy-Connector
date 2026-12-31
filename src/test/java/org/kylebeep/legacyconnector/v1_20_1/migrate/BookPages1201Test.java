package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FilterMask;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.Filterable;
import net.minecraft.server.network.FilteredText;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The tag a mod's paper gets when it is written like a book: every page, and a filtered text beside it where there is one. */
class BookPages1201Test {
    @BeforeAll
    static void bootstrap() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void thePagesAreWrittenAsTheOldServerDid() {
        List<FilteredText> pages = List.of(FilteredText.passThrough("one"), new FilteredText("two", FilterMask.FULLY_FILTERED));
        assertEquals("{filtered_pages:{1:\"<>\"},pages:[\"<one>\",\"<two>\"]}", BookPages1201.tags(pages, s -> "<" + s + ">", false).toString());
        assertEquals("{pages:[\"one\",\"\"]}", BookPages1201.tags(pages, s -> s, true).toString());
    }

    /** What the game wrote stays unless a mod's hook hands another text on; then each page is that text, for a signed book read as a JSON text. */
    @Test
    void aHookOnTheOldCallChangesThePagesOfTheBook() {
        List<FilteredText> pages = List.of(FilteredText.passThrough("one"), new FilteredText("two", FilterMask.FULLY_FILTERED));
        ItemStack signed = new ItemStack(Items.WRITTEN_BOOK);
        WrittenBookContent before = new WrittenBookContent(Filterable.passThrough("title"), "me", 0, List.of(Filterable.passThrough(Component.literal("one"))), true);
        signed.set(DataComponents.WRITTEN_BOOK_CONTENT, before);
        BookPages1201.rewrite(pages, BookPages1201.SIGNED, signed, false);
        assertSame(before, signed.get(DataComponents.WRITTEN_BOOK_CONTENT));
        ResourceLocation font = ResourceLocation.fromNamespaceAndPath("mod", "antique");
        UnaryOperator<String> ink = s -> {
            var page = MiscCompat.fromJson(BookPages1201.SIGNED.apply(s));
            return MiscCompat.toJson(page.withStyle(page.getStyle().withFont(font)));
        };
        BookPages1201.rewrite(pages, ink, signed, false);
        WrittenBookContent after = signed.get(DataComponents.WRITTEN_BOOK_CONTENT);
        assertEquals("me", after.author());
        assertEquals(List.of("one", "two"), after.pages().stream().map(p -> p.raw().getString()).toList());
        for (var p : after.pages()) assertEquals(font, p.raw().getStyle().getFont());
        assertTrue(after.pages().get(0).filtered().isEmpty());
        assertEquals("", after.pages().get(1).filtered().orElseThrow().getString());
        ItemStack quill = new ItemStack(Items.WRITABLE_BOOK);
        quill.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(List.of(Filterable.passThrough("one"))));
        BookPages1201.rewrite(pages, s -> s + "!", quill, true);
        assertEquals(List.of("one!", "!"), quill.get(DataComponents.WRITABLE_BOOK_CONTENT).pages().stream().map(Filterable::raw).toList());
    }
}
