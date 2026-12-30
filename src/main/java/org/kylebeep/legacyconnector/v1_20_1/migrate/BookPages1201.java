package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.server.network.FilteredText;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * {@code ServerGamePacketListenerImpl.updateBookPages}: until 1.20.4 the server wrote a book's pages into the stack's tag with it, and a mod whose own
 * paper is written like a book calls it for that item. 1.21.1 fills the vanilla books' components in its place; the mod's item reads its tag.
 */
public final class BookPages1201 {
    /** The texts 1.20.1's signBook (each page a JSON text) and updateBookContents (the page itself) wrote: 1.21.1 has written these pages already. */
    public static final UnaryOperator<String> SIGNED = page -> MiscCompat.toJson(Component.literal(page));
    public static final UnaryOperator<String> WRITTEN = page -> page;

    private BookPages1201() {}

    /** The pages of a book the game has just filled, written once more when a mod's hook on the old call changed how ({@code text} is not the game's own). */
    public static void rewrite(List<FilteredText> pages, UnaryOperator<String> text, ItemStack book, boolean filteredOnly) {
        if (text == SIGNED || text == WRITTEN || text == null) return;
        WrittenBookContent signed = book.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (signed != null) {
            book.set(DataComponents.WRITTEN_BOOK_CONTENT, signed.withReplacedPages(pages.stream().map(p -> page(p, s -> json(text.apply(s)), filteredOnly)).toList()));
            return;
        }
        WritableBookContent written = book.get(DataComponents.WRITABLE_BOOK_CONTENT);
        if (written != null) book.set(DataComponents.WRITABLE_BOOK_CONTENT, written.withReplacedPages(pages.stream().map(p -> page(p, text, filteredOnly)).toList()));
    }

    private static <T> Filterable<T> page(FilteredText page, Function<String, T> text, boolean filteredOnly) {
        if (filteredOnly) return Filterable.passThrough(text.apply(page.filteredOrEmpty()));
        return new Filterable<>(text.apply(page.raw()), page.isFiltered() ? Optional.of(text.apply(page.filteredOrEmpty())) : Optional.empty());
    }

    private static Component json(String text) {
        Component page = MiscCompat.fromJson(text);
        return page == null ? Component.empty() : page;
    }

    public static void updateBookPages(ServerGamePacketListenerImpl connection, List<FilteredText> pages, UnaryOperator<String> text, ItemStack stack) {
        CompoundTag written = tags(pages, text, connection.player.isTextFilteringEnabled());
        for (String key : List.copyOf(written.getAllKeys())) ItemStackNbt.addTagElement(stack, key, written.get(key));
    }

    /** {@code pages}, and {@code filtered_pages} by page number where a page has a filtered text of its own. */
    static CompoundTag tags(List<FilteredText> pages, UnaryOperator<String> text, boolean filteredOnly) {
        ListTag list = new ListTag();
        CompoundTag filtered = new CompoundTag(), out = new CompoundTag();
        for (int i = 0; i < pages.size(); i++) {
            FilteredText page = pages.get(i);
            list.add(StringTag.valueOf(text.apply(filteredOnly ? page.filteredOrEmpty() : page.raw())));
            if (!filteredOnly && page.isFiltered()) filtered.putString(String.valueOf(i), text.apply(page.filteredOrEmpty()));
        }
        if (!filtered.isEmpty()) out.put("filtered_pages", filtered);
        out.put("pages", list);
        return out;
    }
}
