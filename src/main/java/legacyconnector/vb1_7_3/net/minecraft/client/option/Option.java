package legacyconnector.vb1_7_3.net.minecraft.client.option;

/** Beta's {@code EnumOptions}: the options of the video/audio/control screens, in Beta's order (the ordinal is the id a screen's button carries). */
public enum Option {
    MUSIC("options.music", true, false),
    SOUND("options.sound", true, false),
    INVERT_MOUSE("options.invertMouse", false, true),
    SENSITIVITY("options.sensitivity", true, false),
    RENDER_DISTANCE("options.renderDistance", false, false),
    VIEW_BOBBING("options.viewBobbing", false, true),
    ANAGLYPH("options.anaglyph", false, true),
    ADVANCED_OPENGL("options.advancedOpengl", false, true),
    FRAMERATE_LIMIT("options.framerateLimit", false, false),
    DIFFICULTY("options.difficulty", false, false),
    GRAPHICS("options.graphics", false, false),
    AMBIENT_OCCLUSION("options.ao", false, true),
    GUI_SCALE("options.guiScale", false, false);

    private final String name;
    private final boolean slider, toggle;

    Option(String name, boolean slider, boolean toggle) {
        this.name = name;
        this.slider = slider;
        this.toggle = toggle;
    }

    public static Option getById(int id) { return id >= 0 && id < values().length ? values()[id] : null; }
    public int getId() { return ordinal(); }
    public String getName() { return name; }
    public boolean isSlider() { return slider; }
    public boolean isToggle() { return toggle; }
}
