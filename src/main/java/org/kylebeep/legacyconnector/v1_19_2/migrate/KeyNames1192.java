package org.kylebeep.legacyconnector.v1_19_2.migrate;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * A key's name as mods of 1.14.4 to 1.19.2 got it: the keyboard layout's own ("g"). 1.20.1 is the first of our versions that turns it into capitals
 * (read in {@code InputConstants.Type} of 1.16.5 to 1.21.1 and {@code KeyMapping} of 1.15.2). The game's own screens keep theirs.
 */
public final class KeyNames1192 {
    /** The old key kept its text after the first question too. */
    private static final Map<InputConstants.Key, Component> NAMES = new ConcurrentHashMap<>();
    private static final ClassValue<Boolean> OWN = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return type.getMethod("getTranslatedKeyMessage").getDeclaringClass() != KeyMapping.class;
            } catch (ReflectiveOperationException | LinkageError e) {
                return true;
            }
        }
    };

    private KeyNames1192() {}

    /** {@code InputConstants.Key.getDisplayName()}. */
    public static Component displayName(InputConstants.Key key) {
        if (key.getType() != InputConstants.Type.KEYSYM || key.getValue() == GLFW.GLFW_KEY_UNKNOWN) return key.getDisplayName();
        return NAMES.computeIfAbsent(key, k -> name(k.getName(), GLFW.glfwGetKeyName(k.getValue(), -1)));
    }

    static Component name(String key, String layout) {
        return layout == null ? Component.translatable(key) : Component.literal(layout);
    }

    /** {@code KeyMapping.getTranslatedKeyMessage()}: with Forge's "CTRL + " in front; a mod's own key class that answers itself is asked. */
    public static Component message(KeyMapping mapping) {
        if (OWN.get(mapping.getClass())) return mapping.getTranslatedKeyMessage();
        InputConstants.Key key = mapping.getKey();
        return mapping.getKeyModifier().getCombinedName(key, () -> displayName(key));
    }
}
