package legacyconnector.v1_7_10.codechicken.lib.config;

/** A tag of a CodeChickenLib config file: an optional value, comment and child tags. */
public class ConfigTag extends ConfigTagParent {
    public final ConfigTagParent parent;
    public final String name;
    public String value;

    public ConfigTag(ConfigTagParent parent, String name) {
        this.parent = parent;
        this.name = name;
    }

    public String getNameQualifier() {
        String q = parent == null ? "" : parent.getNameQualifier();
        return q.isEmpty() ? name : q + "." + name;
    }

    public String getValue() {
        return value;
    }

    @Override
    public void saveConfig() {
        if (parent != null) parent.saveConfig();
    }

    public String getValue(String defaultValue) {
        setDefaultValue(defaultValue);
        return value;
    }

    /** Sets and writes the value. The setters return nothing, as CodeChickenLib's do: a call is linked by its return type too. */
    public void setValue(String s) {
        value = s;
        saveConfig();
    }

    public void setDefaultValue(String s) {
        if (value == null) setValue(s);
    }

    public int getIntValue() {
        return Integer.parseInt(value.trim());
    }

    public int getIntValue(int defaultValue) {
        try {
            if (value != null) return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            // fall through to the default, as the original does
        }
        setIntValue(defaultValue);
        return defaultValue;
    }

    public void setIntValue(int i) {
        setValue(Integer.toString(i));
    }

    public int getHexValue() {
        return Integer.parseUnsignedInt(value.trim().replace("0x", ""), 16);
    }

    public int getHexValue(int defaultValue) {
        try {
            if (value != null) return Integer.parseUnsignedInt(value.trim().replace("0x", ""), 16);
        } catch (NumberFormatException ignored) {
            // default
        }
        setHexValue(defaultValue);
        return defaultValue;
    }

    public void setHexValue(int i) {
        setValue("0x" + Integer.toHexString(i).toUpperCase());
    }

    public boolean getBooleanValue() {
        return Boolean.parseBoolean(value.trim());
    }

    public boolean getBooleanValue(boolean defaultValue) {
        if (value != null && (value.trim().equalsIgnoreCase("true") || value.trim().equalsIgnoreCase("false"))) return Boolean.parseBoolean(value.trim());
        setBooleanValue(defaultValue);
        return defaultValue;
    }

    public void setBooleanValue(boolean b) {
        setValue(Boolean.toString(b));
    }

    public ConfigTag setComment(String comment) {
        this.comment = comment;
        return this;
    }

    /** CodeChickenLib's covariant form (CodeChickenCore's plugin chains {@code getTag(..).setComment(..).useBraces()}). */
    @Override
    public ConfigTag useBraces() {
        super.useBraces();
        return this;
    }

    /** An empty line before the tag in a written file; the layer writes none. */
    public ConfigTag setNewLine(boolean newLine) {
        return this;
    }

    /** The tag's place among its siblings when written; tags are written in the order they were made. */
    public ConfigTag setPosition(int position) {
        return this;
    }

    void writeTag(StringBuilder out, String indent) {
        if (comment != null) for (String line : comment.split("\n")) out.append(indent).append("# ").append(line).append('\n');
        out.append(indent).append(name);
        if (value != null) out.append('=').append(value);
        if (!children.isEmpty()) {
            out.append(" {\n");
            write(out, indent + "    ");
            out.append(indent).append("}\n");
        } else {
            out.append('\n');
        }
    }
}
