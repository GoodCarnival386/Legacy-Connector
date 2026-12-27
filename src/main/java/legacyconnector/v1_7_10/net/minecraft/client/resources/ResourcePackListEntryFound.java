package legacyconnector.v1_7_10.net.minecraft.client.resources;

import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreenResourcePacks;

/** A pack of the repository in the resource packs screen. */
public class ResourcePackListEntryFound extends ResourcePackListEntry {
    private final ResourcePackRepository.Entry field_148319_c;

    public ResourcePackListEntryFound(GuiScreenResourcePacks gui, ResourcePackRepository.Entry entry) {
        super(gui);
        this.field_148319_c = entry;
    }

    @Override
    protected void func_148313_c() {
        field_148319_c.bindTexturePackIcon(field_148317_a.getTextureManager());
    }

    @Override
    protected String func_148311_a() {
        return field_148319_c.getTexturePackDescription();
    }

    @Override
    protected String func_148312_b() {
        return field_148319_c.getResourcePackName();
    }

    public ResourcePackRepository.Entry func_148318_i() {
        return field_148319_c;
    }
}
