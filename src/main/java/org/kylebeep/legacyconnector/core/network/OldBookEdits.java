package org.kylebeep.legacyconnector.core.network;

import java.util.List;
import java.util.Optional;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.component.WritableBookContent;

/**
 * The old game's {@code MC|BEdit} and {@code MC|BSign}: a book screen (a mod's own too) sent the whole edited stack. The server took the pages, and the title
 * when it was signed, for the book and quill in the player's main hand and wrote the author itself. The modern server does the same for its own packet.
 */
public final class OldBookEdits {
    private OldBookEdits() {}

    /** The modern form of an edit; {@code title} is null when the book is not signed. */
    public static ServerboundEditBookPacket packet(int slot, List<String> pages, String title) {
        List<String> kept = pages.stream().limit(WritableBookContent.MAX_PAGES)
                // a longer page could not be saved in a book and quill; a signed one holds it
                .map(page -> title == null && page.length() > WritableBookContent.PAGE_EDIT_LENGTH ? page.substring(0, WritableBookContent.PAGE_EDIT_LENGTH) : page).toList();
        return new ServerboundEditBookPacket(slot, kept, Optional.ofNullable(title));
    }

    /** On the server; an edit that is null (not a valid one) is ignored. */
    public static void accept(ServerPlayer player, ServerboundEditBookPacket edit) {
        if (player != null && player.connection != null && edit != null) player.connection.handleEditBook(edit);
    }
}
