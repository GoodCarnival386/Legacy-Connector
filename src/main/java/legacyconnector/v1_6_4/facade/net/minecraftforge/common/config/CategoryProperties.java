package legacyconnector.v1_6_4.facade.net.minecraftforge.common.config;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import legacyconnector.v1_7_10.net.minecraftforge.common.config.ConfigCategory;
import legacyconnector.v1_7_10.net.minecraftforge.common.config.Configuration;
import legacyconnector.v1_7_10.net.minecraftforge.common.config.Property;

/** The properties of one category of a config file as the {@code TreeMap} Forge 4 had them in: reads and writes go to the category. */
final class CategoryProperties extends TreeMap<String, Property> {
    private final transient Configuration file;
    private final String name;

    CategoryProperties(Configuration file, String name) {
        this.file = file;
        this.name = name;
    }

    /** Asked each time: loading the file makes its categories anew. */
    private ConfigCategory category() {
        return file.getCategory(name);
    }

    @Override
    public Property get(Object key) {
        return category().get(key);
    }

    @Override
    public boolean containsKey(Object key) {
        return category().containsKey(key);
    }

    @Override
    public boolean containsValue(Object value) {
        return category().containsValue(value);
    }

    @Override
    public Property put(String key, Property value) {
        return category().put(key, value);
    }

    @Override
    public void putAll(Map<? extends String, ? extends Property> all) {
        category().putAll(all);
    }

    @Override
    public Property remove(Object key) {
        return category().remove(key);
    }

    @Override
    public void clear() {
        category().clear();
    }

    @Override
    public int size() {
        return category().size();
    }

    @Override
    public boolean isEmpty() {
        return category().isEmpty();
    }

    @Override
    public Set<String> keySet() {
        return category().keySet();
    }

    @Override
    public Collection<Property> values() {
        return category().values();
    }

    @Override
    public Set<Map.Entry<String, Property>> entrySet() {
        return category().entrySet();
    }
}
