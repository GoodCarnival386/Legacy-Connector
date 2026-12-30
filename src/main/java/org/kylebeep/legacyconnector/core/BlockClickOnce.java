package org.kylebeep.legacyconnector.core;

import com.google.common.collect.MapMaker;
import java.util.Map;
import java.util.Objects;
import net.neoforged.neoforge.common.util.TriState;

/**
 * Up to 1.8 a right-click was one event. Since 1.9 the game asks for the main hand and, when that did nothing, for the off hand: the
 * legacy event is posted for the main hand only, and what the handlers answered also holds for the off hand's turn of the same click.
 */
public final class BlockClickOnce {
    /** {@code at}: the clicked block, or null for a click with the held item. */
    public record Answer(Object at, boolean canceled, TriState useBlock, TriState useItem) {}

    /** By identity: the client's and the server's player of a single player game are equal. */
    private static final Map<Object, Answer> BLOCK = new MapMaker().weakKeys().makeMap(), ITEM = new MapMaker().weakKeys().makeMap();

    private BlockClickOnce() {}

    public static void mainHand(Object player, Answer answer) {
        (answer.at() == null ? ITEM : BLOCK).put(player, answer);
    }

    /** What the handlers left to the held item after they refused the block: the click ends there, though the item's first word was heard. */
    private static final Map<Object, Object> ITEM_REFUSED = new MapMaker().weakKeys().makeMap();

    /** Whether the held item is kept from the block {@code at}, until the next click. */
    public static void refuseItem(Object player, Object at, boolean refused) {
        if (refused) ITEM_REFUSED.put(player, at);
        else ITEM_REFUSED.remove(player);
    }

    public static boolean itemRefused(Object player, Object at) {
        return at.equals(ITEM_REFUSED.get(player));
    }

    /** The main hand's answer for this click, or null when it had none. */
    public static Answer offHand(Object player, Object at) {
        Answer answer = (at == null ? ITEM : BLOCK).get(player);
        return answer != null && Objects.equals(answer.at(), at) ? answer : null;
    }
}
