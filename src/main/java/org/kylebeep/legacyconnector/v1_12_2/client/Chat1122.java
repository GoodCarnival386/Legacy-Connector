package org.kylebeep.legacyconnector.v1_12_2.client;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiIngame;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/**
 * A chat window of a mod: a {@code GuiNewChat} subclass put into the HUD's {@code persistantChatGUI}, or answered by a mod HUD's {@code getChatGUI}.
 * 1.12.2 and 1.8.9 drew it and gave it every message, scroll and click; here the modern chat window asks it at the same points
 * ({@code ChatComponentReplacedMixin}). What the mod leaves to {@code GuiNewChat} comes back to the modern chat, which then goes on as usual.
 *
 * <p>The modern chat keeps the messages too (the original had the mod's list only): it takes over again when the mod's chat fails.
 */
public final class Chat1122 {
    /** Chats that threw: the game's is used again instead of them. */
    private static final Set<GuiNewChat> FAILED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    /** {@code GuiNewChat}'s own methods are at work on the modern chat, which must not ask the mod's chat again (all on the render thread). */
    private static boolean gamePart;
    /** The mod's chat asked last left at least a part to {@code GuiNewChat}. */
    private static boolean reached;
    private static boolean listening;

    private Chat1122() {}

    /** From now on a mod can have replaced the chat (called once there are 1.12.2 mods). */
    static void listen() {
        listening = true;
    }

    /** The mod's chat in use, null for the game's. */
    private static GuiNewChat replaced() {
        if (!listening || gamePart) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gui == null || !mc.isSameThread()) return null;
        GuiIngame hud = legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().ingameGUI;
        GuiNewChat chat = hud == null ? null : hud.getChatGUI();
        return isOwn(chat) && !FAILED.contains(chat) ? chat : null;
    }

    static boolean isOwn(GuiNewChat chat) {
        return chat != null && chat.getClass() != GuiNewChat.class;
    }

    /** Asks the mod's chat; null when there is none or it failed, else its answer and whether {@code GuiNewChat}'s own method was part of it. */
    private static <T> Answer<T> ask(String what, Function<GuiNewChat, T> question) {
        GuiNewChat chat = replaced();
        return chat == null ? null : ask(chat, what, question);
    }

    static <T> Answer<T> ask(GuiNewChat chat, String what, Function<GuiNewChat, T> question) {
        boolean before = reached;
        reached = false;
        try {
            T value = question.apply(chat);
            return new Answer<>(value, reached);
        } catch (RuntimeException | LinkageError e) {
            FAILED.add(chat);
            RenderErrors1122.report(what + " the chat " + chat.getClass().getName() + " (the game's chat is used instead from now on)", e);
            return null;
        } finally {
            reached = before;
        }
    }

    /** What {@code GuiNewChat}'s own methods do: done on the modern chat itself, also when a mod's chat calls super from anywhere. */
    public static <T> T gamePart(java.util.function.Supplier<T> work) {
        boolean before = gamePart;
        gamePart = true;
        reached = true;
        try {
            return work.get();
        } finally {
            gamePart = before;
        }
    }

    public static void gamePart(Runnable work) {
        gamePart(() -> {
            work.run();
            return null;
        });
    }

    record Answer<T>(T value, boolean gameReached) {}

    private static Answer<Void> tell(String what, Consumer<GuiNewChat> message) {
        return ask(what, chat -> {
            message.accept(chat);
            return null;
        });
    }

    // ------------------------------------------------------------------ what the modern chat asks; true: it has nothing left to do

    /** Drawn from 48 above the bottom edge, where 1.12.2's HUD had moved the origin to. */
    public static boolean draw(GuiGraphics graphics, int updateCounter) {
        if (replaced() == null) return false;
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, graphics.guiHeight() - 48.0F, 0.0F);
        RenderContext.beginGui(graphics);
        try {
            return tell("drawing", chat -> chat.drawChat(updateCounter)) != null;
        } finally {
            RenderContext.end();
            graphics.pose().popPose();
        }
    }

    public static boolean add(Component message) {
        var answer = tell("adding a message to", chat -> chat.printChatMessage(Fields1122.legacy(message)));
        return answer != null && answer.gameReached();
    }

    public static boolean clear(boolean sentToo) {
        var answer = tell("clearing", chat -> chat.clearChatMessages(sentToo));
        return answer != null && answer.gameReached();
    }

    public static boolean refresh() {
        var answer = tell("refreshing", GuiNewChat::refreshChat);
        return answer != null && answer.gameReached();
    }

    public static boolean sent(String message) {
        var answer = tell("adding a sent message to", chat -> chat.addToSentMessages(message));
        return answer != null && answer.gameReached();
    }

    public static boolean scroll(int lines) {
        return tell("scrolling", chat -> chat.scroll(lines)) != null;
    }

    public static boolean resetScroll() {
        return tell("scrolling", GuiNewChat::resetScroll) != null;
    }

    /** The lines of a page, for a page up or down; null for the modern answer. */
    public static Integer lineCount() {
        var answer = ask("measuring", GuiNewChat::getLineCount);
        return answer == null ? null : answer.value();
    }

    /** What is under the mouse (GUI pixels from the top left): the mod's chat is asked in window pixels from the bottom left, as {@code GuiChat} did. */
    public static java.util.Optional<Style> clicked(double x, double y) {
        var window = Minecraft.getInstance().getWindow();
        int mouseX = (int) (x * window.getWidth() / window.getGuiScaledWidth());
        int mouseY = window.getHeight() - 1 - (int) (y * window.getHeight() / window.getGuiScaledHeight());
        var answer = ask("reading", chat -> chat.getChatComponent(mouseX, mouseY));
        if (answer == null) return null;
        return answer.value() == null ? java.util.Optional.empty() : java.util.Optional.of(answer.value().getStyle().mcc$modern());
    }

    public static boolean inUse() {
        return replaced() != null;
    }
}
