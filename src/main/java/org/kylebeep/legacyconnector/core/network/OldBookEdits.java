package org.kylebeep.legacyconnector.core.network;

import java.util.List;
import java.util.Optional;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * The old game's {@code MC|BEdit} and {@code MC|BSign}: a book screen (a mod's own too) sent the whole edited stack. The server took the pages, and the title
 * when it was signed, for the book and quill in the player's main hand and wrote the author itself. The modern server does the same for its own packet.
 */
public final class OldBookEdits {
    /** A signed page is saved as JSON text of limited length, where one character takes up to six. */
    static final int SIGNED_PAGE_LENGTH = (WrittenBookContent.PAGE_LENGTH - 2) / 6;

    private OldBookEdits() {}

    /** Find the exact book being edited, not merely another writable book with the same contents. */
    public static InteractionHand handOf(Inventory inventory, ItemStack book) {
        if (!book.is(Items.WRITABLE_BOOK)) return null;
        if (inventory.getItem(inventory.selected) == book) return InteractionHand.MAIN_HAND;
        return inventory.getItem(Inventory.SLOT_OFFHAND) == book ? InteractionHand.OFF_HAND : null;
    }

    /**
     * The hand an edit is written to. The old server wrote it into the book and quill the player held then, whatever stack the screen had: the held one is
     * another object as soon as the server sends the slot again, or when a mod opened the screen with a copy. {@code opened} is the hand that held the book
     * when the screen was opened, null when neither did. Null when there is nothing to write to, or for an item that is no book and quill.
     */
    public static InteractionHand writtenHand(Inventory inventory, ItemStack book, InteractionHand opened) {
        if (!book.is(Items.WRITABLE_BOOK)) return null;
        var hand = handOf(inventory, book);
        if (hand != null) return hand;
        if (opened != null) return holdsBook(inventory, opened) ? opened : null;
        if (holdsBook(inventory, InteractionHand.MAIN_HAND)) return InteractionHand.MAIN_HAND;
        return holdsBook(inventory, InteractionHand.OFF_HAND) ? InteractionHand.OFF_HAND : null;
    }

    private static boolean holdsBook(Inventory inventory, InteractionHand hand) {
        return inventory.getItem(hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : inventory.selected).is(Items.WRITABLE_BOOK);
    }

    /** The edit for the hand of {@link #writtenHand}; null when there is none. */
    public static ServerboundEditBookPacket heldPacket(Inventory inventory, ItemStack book, InteractionHand opened, List<String> pages, String title) {
        var hand = writtenHand(inventory, book, opened);
        if (hand == null) return null;
        return packet(hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : inventory.selected, pages, title);
    }

    /** The modern form of an edit; {@code title} is null when the book is not signed. */
    public static ServerboundEditBookPacket packet(int slot, List<String> pages, String title) {
        // a longer page could not be saved, and the player's file with it (the old screens wrote up to 256 characters)
        int longest = title == null ? WritableBookContent.PAGE_EDIT_LENGTH : SIGNED_PAGE_LENGTH;
        List<String> kept = pages.stream().limit(WritableBookContent.MAX_PAGES).map(page -> page.length() > longest ? page.substring(0, longest) : page).toList();
        return new ServerboundEditBookPacket(slot, kept, Optional.ofNullable(title));
    }

    /** On the server; an edit that is null (not a valid one) is ignored. */
    public static void accept(ServerPlayer player, ServerboundEditBookPacket edit) {
        if (player != null && player.connection != null && edit != null) player.connection.handleEditBook(edit);
    }
}
