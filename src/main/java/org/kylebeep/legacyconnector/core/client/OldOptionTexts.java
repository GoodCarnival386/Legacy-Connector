package org.kylebeep.legacyconnector.core.client;

import java.util.function.IntFunction;
import java.util.function.UnaryOperator;

/** The button texts of the options as {@code GameSettings.getKeyBinding} of 1.7.10 and 1.12.2 made them: what comes after "FOV: ". */
public final class OldOptionTexts {
    private OldOptionTexts() {}

    /**
     * A slider's text.
     *
     * @param option the name of the option's constant
     * @param value its value in its own unit
     * @param part where it stands between its ends, 0 to 1
     * @param max its largest value
     * @param words the translation of a key
     * @param fps the text of a frame rate, which 1.7.10 wrote itself and 1.12.2 had translated
     * @param chunks the same for a render distance
     */
    public static String slider(String option, float value, float part, float max, UnaryOperator<String> words, IntFunction<String> fps, IntFunction<String> chunks) {
        return switch (option) {
            case "SENSITIVITY" -> part == 0.0F ? words.apply("options.sensitivity.min") : part == 1.0F ? words.apply("options.sensitivity.max")
                    : (int) (part * 200.0F) + "%";
            case "FOV" -> value == 70.0F ? words.apply("options.fov.min") : value == 110.0F ? words.apply("options.fov.max") : String.valueOf((int) value);
            case "FRAMERATE_LIMIT" -> value == max ? words.apply("options.framerateLimit.max") : fps.apply((int) value);
            case "GAMMA" -> part == 0.0F ? words.apply("options.gamma.min") : part == 1.0F ? words.apply("options.gamma.max") : "+" + (int) (part * 100.0F) + "%";
            case "SATURATION" -> (int) (part * 400.0F) + "%";
            case "CHAT_OPACITY" -> (int) (part * 90.0F + 10.0F) + "%";
            case "CHAT_HEIGHT_FOCUSED", "CHAT_HEIGHT_UNFOCUSED" -> (int) Math.floor(part * 160.0F + 20.0F) + "px";
            case "CHAT_WIDTH" -> (int) Math.floor(part * 280.0F + 40.0F) + "px";
            case "RENDER_DISTANCE" -> chunks.apply((int) value);
            case "ANISOTROPIC_FILTERING" -> value == 1.0F ? words.apply("options.off") : String.valueOf((int) value);
            case "MIPMAP_LEVELS" -> value == 0.0F ? words.apply("options.off") : String.valueOf((int) value);
            default -> part == 0.0F ? words.apply("options.off") : (int) (part * 100.0F) + "%";
        };
    }

    /** The key of a value in an option's list; one the list does not have is the first. */
    public static String pick(String[] keys, int value) {
        return keys[value < 0 || value >= keys.length ? 0 : value];
    }

    /** The GUI scale's text. The modern option goes past the old list's end; such a scale is shown as its number, as the game does. */
    public static String scale(String[] keys, int value, UnaryOperator<String> words) {
        return value >= keys.length ? String.valueOf(value) : words.apply(pick(keys, value));
    }
}
