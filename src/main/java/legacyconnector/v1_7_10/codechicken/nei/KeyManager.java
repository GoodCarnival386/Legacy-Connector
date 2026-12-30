package legacyconnector.v1_7_10.codechicken.nei;

import java.util.LinkedList;

/** The keys of the later NEI by name; {@link NEIClientConfig} holds them. */
public class KeyManager {
    public interface IKeyStateTracker {
        void tickKeyStates();
    }

    public static LinkedList<IKeyStateTracker> trackers = new LinkedList<>();

    /** The key, 0 for none. */
    public static int getKeyCode(String name) {
        return NEIClientConfig.getKeyBinding(name) & 0xFFFFFF;
    }

    public static boolean isKeyDown(String name) {
        int key = getKeyCode(name);
        return key > 0 && key < 256 && legacyconnector.v1_7_10.org.lwjgl.input.Keyboard.isKeyDown(key);
    }

    public static boolean isHashDown(String name) {
        return NEIClientConfig.isKeyHashDown(name);
    }

    public static String getKeyName(String name) {
        return NEIClientConfig.getKeyName(name);
    }

    public static String getKeyName(String name, int modifiers) {
        return NEIClientConfig.getKeyName(name, modifiers);
    }
}
