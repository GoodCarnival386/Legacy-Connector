package legacyconnector.v1_7_10.codechicken.lib.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A node of a CodeChickenLib config file that has named child tags. */
public abstract class ConfigTagParent {
    public static final String[] EMPTY = new String[0];
    public final Map<String, ConfigTag> children = new LinkedHashMap<>();
    public String comment;
    public boolean brace = true;
    public int newlinemode = 1;

    /** The child tag with the name (created, also through dots in the name, when missing). */
    public ConfigTag getTag(String tagname) {
        return getTag(tagname, true);
    }

    public ConfigTag getTag(String tagname, boolean create) {
        int dot = tagname.indexOf('.');
        String head = dot < 0 ? tagname : tagname.substring(0, dot);
        ConfigTag tag = children.get(head);
        if (tag == null) {
            if (!create) return null;
            tag = new ConfigTag(this, head);
            children.put(head, tag);
        }
        return dot < 0 ? tag : tag.getTag(tagname.substring(dot + 1), create);
    }

    public boolean containsTag(String tagname) {
        return getTag(tagname, false) != null;
    }

    /** Whether there was such a tag (CodeChickenCore's coremod drops an old option this way). */
    public boolean removeTag(String tagname) {
        int dot = tagname.indexOf('.');
        if (dot < 0) {
            if (children.remove(tagname) == null) return false;
            saveConfig();
            return true;
        }
        ConfigTag sub = children.get(tagname.substring(0, dot));
        return sub != null && sub.removeTag(tagname.substring(dot + 1));
    }

    /** The child tags by name. */
    public Map<String, ConfigTag> childTagMap() {
        return children;
    }

    /** Writes the file the tag belongs to. */
    public abstract void saveConfig();

    public List<ConfigTag> getSortedTagList() {
        List<ConfigTag> list = new ArrayList<>(children.values());
        list.sort((a, b) -> a.name.compareTo(b.name));
        return Collections.unmodifiableList(list);
    }

    public boolean hasChildTags() {
        return !children.isEmpty();
    }

    public ConfigTagParent setComment(String comment) {
        this.comment = comment;
        return this;
    }

    public ConfigTagParent useBraces() {
        brace = true;
        return this;
    }

    /** Where a written file gets empty lines; the layer writes none. */
    public ConfigTagParent setNewLineMode(int mode) {
        newlinemode = mode;
        return this;
    }

    public abstract String getNameQualifier();

    void write(StringBuilder out, String indent) {
        for (ConfigTag t : children.values()) t.writeTag(out, indent);
    }
}
