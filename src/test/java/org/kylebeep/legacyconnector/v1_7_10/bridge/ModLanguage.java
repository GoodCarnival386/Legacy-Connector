package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.Map;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

/** A loaded language that asks {@link LegacyLang} as the client's does through {@code ClientLanguageLegacyKeysMixin}, which a unit test has not. */
public final class ModLanguage extends Language {
    private final Map<String, String> storage;

    public ModLanguage(Map<String, String> storage) {
        this.storage = Map.copyOf(storage);
    }

    /** What a list shows for an entity type. */
    public String show(net.minecraft.world.entity.EntityType<?> type) {
        return getOrDefault(type.getDescriptionId(), type.getDescriptionId());
    }

    @Override
    public String getOrDefault(String key, String defaultValue) {
        String stored = storage.get(key);
        if (stored != null) return LegacyLang.entityLabel(this, key, stored);
        String legacy = LegacyLang.lookup(this, key);
        return legacy == null ? defaultValue : legacy;
    }

    @Override
    public boolean has(String key) {
        return storage.containsKey(key) || LegacyLang.lookup(this, key) != null;
    }

    @Override
    public boolean isDefaultRightToLeft() {
        return false;
    }

    @Override
    public FormattedCharSequence getVisualOrder(FormattedText text) {
        return FormattedCharSequence.EMPTY;
    }

    @Override
    public Map<String, String> getLanguageData() {
        return storage;
    }
}
