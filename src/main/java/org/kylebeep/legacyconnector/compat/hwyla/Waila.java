package org.kylebeep.legacyconnector.compat.hwyla;

/** Waila's main class as far as other mods read it: its settings, of which "show the tooltip" is the one they change (while something of theirs is on the screen). */
public final class Waila {
    public static final JsonConfig<WailaConfig> CONFIG = new JsonConfig<>(new WailaConfig());

    private Waila() {}

    /** Waila's settings file. */
    public static class JsonConfig<T> {
        private final T value;

        JsonConfig(T value) {
            this.value = value;
        }

        public T get() {
            return value;
        }

        public void save() {}
    }

    /** The settings. */
    public static class WailaConfig {
        private final ConfigGeneral general = new ConfigGeneral();

        public ConfigGeneral getGeneral() {
            return general;
        }
    }

    /** The general ones. */
    public static class ConfigGeneral {
        private volatile boolean displayTooltip = true;

        public void setDisplayTooltip(boolean displayTooltip) {
            this.displayTooltip = displayTooltip;
        }

        public boolean shouldDisplayTooltip() {
            return displayTooltip;
        }
    }
}
