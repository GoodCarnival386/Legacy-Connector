package org.kylebeep.legacyconnector.v1_7_10.client;

/**
 * The GL state Forge's GuiIngameForge (1.7.10 and 1.12.2) posted each HUD overlay event in: handlers draw without setting it themselves, and a
 * new frame starts with blending off. It is the state of a frame without a tool highlight, record text or chat line, each of which changed it for
 * the elements after it. The colour was white, which a new frame has already.
 */
public final class HudGlState {
    public enum State {
        /** Blending off, alpha test on. */
        PLAIN,
        BLEND,
        /** Blending on, alpha test off: around the chat and the player list. */
        BLEND_NO_ALPHA,
        /** Blending on with the crosshair's inverting function, which 1.12.2 did not put back. */
        BLEND_INVERT
    }

    private HudGlState() {}

    /** 1.7.10, by the name of the {@code ElementType}; null where the caller's state reached the handler. */
    public static State of1710(String element, boolean post) {
        return switch (element) {
            case "ALL" -> post ? State.BLEND : null;
            case "HELMET", "PORTAL", "DEBUG", "TEXT" -> State.BLEND;
            case "CROSSHAIRS" -> post ? State.PLAIN : State.BLEND;
            case "EXPERIENCE", "JUMPBAR" -> post ? State.BLEND : State.PLAIN;
            case "CHAT" -> State.BLEND_NO_ALPHA;
            case "PLAYER_LIST" -> post ? State.PLAIN : State.BLEND_NO_ALPHA;
            default -> State.PLAIN;
        };
    }

    /**
     * 1.12.2, which drew the hotbar before the crosshair. {@code firstPerson}: only then was a crosshair drawn. {@code textRows}: the HUD text had
     * lines, whose backgrounds switched blending off. {@code effects}: the player has one, whose icon switched it on again.
     */
    public static State of1122(String element, boolean post, java.util.function.BooleanSupplier firstPerson, boolean textRows,
            java.util.function.BooleanSupplier effects) {
        return switch (element) {
            case "ALL" -> post ? State.BLEND : null;
            case "VIGNETTE", "HELMET", "PORTAL", "DEBUG", "BOSSINFO" -> State.BLEND;
            case "TEXT" -> post && textRows ? State.PLAIN : State.BLEND;
            case "POTION_ICONS" -> textRows && !(post && effects.getAsBoolean()) ? State.PLAIN : State.BLEND;
            case "SUBTITLES" -> textRows && !effects.getAsBoolean() ? State.PLAIN : State.BLEND;
            case "HOTBAR" -> post ? State.PLAIN : State.BLEND;
            case "CROSSHAIRS" -> !post ? State.PLAIN : firstPerson.getAsBoolean() ? State.BLEND_INVERT : State.BLEND;
            case "BOSSHEALTH" -> post ? State.PLAIN : firstPerson.getAsBoolean() ? State.BLEND_INVERT : State.BLEND;
            case "EXPERIENCE", "JUMPBAR" -> post ? State.BLEND : State.PLAIN;
            case "CHAT" -> State.BLEND_NO_ALPHA;
            case "PLAYER_LIST" -> post ? State.BLEND : State.BLEND_NO_ALPHA;
            default -> State.PLAIN;
        };
    }

    /** Sets the state in the frame of the event about to be posted. */
    public static void apply(State state) {
        if (state == null) return;
        boolean invert = state == State.BLEND_INVERT;
        RenderContext.setBlend(state != State.PLAIN);
        RenderContext.setBlendFunc(invert ? 775 : 770, invert ? 769 : 771); // GL_ONE_MINUS_DST_COLOR, GL_ONE_MINUS_SRC_COLOR
        RenderContext.setAlphaTest(state != State.BLEND_NO_ALPHA);
    }
}
