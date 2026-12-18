package org.kylepitcock.legacyconnector.v1_19_2.migrate;

/**
 * Forward stage C (1.19.2 to 1.20.1): class names of stack frames as 1.19.2 code saw them. 1.19.2 drew GUI through the static helpers of
 * {@code GuiComponent}; 1.20 moved them to {@code GuiGraphics}, which the game (and hosted mods, through {@link LegacyGuiComponent}) calls now. Code that
 * walks the stack and compares frames against {@code GuiComponent.class} (to find which screen or HUD part is drawing) reads a {@code GuiGraphics} frame
 * as the GUI helper frame it was looking for: the class literal of such code names {@link LegacyGuiComponent} after this stage, so that is the name the
 * frame answers. Every other frame keeps its name.
 */
public final class Frames1192 {
    private static final String GUI_GRAPHICS = "net.minecraft.client.gui.GuiGraphics";
    private static final String GUI_COMPONENT = LegacyGuiComponent.class.getName();

    private Frames1192() {}

    static String legacyName(String className) {
        return GUI_GRAPHICS.equals(className) ? GUI_COMPONENT : className;
    }

    /** {@code StackWalker.StackFrame.getClassName()}. */
    public static String className(StackWalker.StackFrame frame) {
        return legacyName(frame.getClassName());
    }

    /** {@code StackTraceElement.getClassName()}. */
    public static String className(StackTraceElement frame) {
        return legacyName(frame.getClassName());
    }
}
