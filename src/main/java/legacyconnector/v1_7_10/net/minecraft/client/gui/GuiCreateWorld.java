package legacyconnector.v1_7_10.net.minecraft.client.gui;

/**
 * 1.7.10's new-world screen; displaying it opens the modern world creation screen (see ClientGui). The settings screens of mods' world types get the
 * one standing for the open creation screen and write their settings text into it.
 */
public class GuiCreateWorld extends GuiScreen {
    protected GuiScreen field_146332_f;
    /** The settings text of the world type (the {@code generatorOptions} of the world's data). */
    public String field_146334_a = "";
    /** The chosen type's place in {@code WorldType.worldTypes}. */
    public int field_146331_K;

    public GuiCreateWorld(GuiScreen parent) {
        this.field_146332_f = parent;
    }

    public GuiScreen mcc$parent() {
        return field_146332_f;
    }
}
