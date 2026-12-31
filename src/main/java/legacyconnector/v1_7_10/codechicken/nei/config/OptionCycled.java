package legacyconnector.v1_7_10.codechicken.nei.config;

/** An option whose button steps through numbered choices: its value is the number in its config tag, its text the translation of the name with that number. */
public class OptionCycled extends OptionButton {
    public final int count;
    /** Whether the name stands before the button. */
    public final boolean prefixed;

    public OptionCycled(String name, int count, boolean prefixed) {
        super(name);
        this.count = count;
        this.prefixed = prefixed;
    }

    public OptionCycled(String name, int count) {
        this(name, count, false);
    }

    public int value() {
        return renderTag().getIntValue();
    }

    public void setValue(int value) {
        getTag().setIntValue(value);
    }

    @Override
    public String getButtonText() {
        return translateN(name + "." + value());
    }

    @Override
    public String getPrefix() {
        return prefixed ? translateN(name) : null;
    }

    /** The choice's own tooltip, or the option's. */
    @Override
    public String getTooltip() {
        String key = name + "." + value() + ".tip";
        String tip = translateN(key);
        return tip.equals(namespaced(key)) ? super.getTooltip() : tip;
    }

    @Override
    public boolean onClick(int button) {
        return cycle();
    }

    /** The next valid choice; false when there is no other. */
    public boolean cycle() {
        int next = value();
        do next = (next + 1) % count; while (!optionValid(next));
        if (next == value()) return false;
        setValue(next);
        return true;
    }

    public boolean optionValid(int index) {
        return true;
    }
}
