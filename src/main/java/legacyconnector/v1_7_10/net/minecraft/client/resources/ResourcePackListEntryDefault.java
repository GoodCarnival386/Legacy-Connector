package legacyconnector.v1_7_10.net.minecraft.client.resources;

import java.io.IOException;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreenResourcePacks;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.DynamicTexture;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureUtil;
import legacyconnector.v1_7_10.net.minecraft.client.resources.data.PackMetadataSection;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/** The game's own resources, always last in the list of chosen packs. */
public class ResourcePackListEntryDefault extends ResourcePackListEntry {
    private final IResourcePack field_148320_d;
    private final ResourceLocation field_148321_e;

    public ResourcePackListEntryDefault(GuiScreenResourcePacks gui) {
        super(gui);
        this.field_148320_d = field_148317_a.getResourcePackRepository().rprDefaultResourcePack;
        DynamicTexture icon = TextureUtil.missingTexture;
        try {
            var image = field_148320_d.getPackImage();
            if (image != null) icon = new DynamicTexture(image);
        } catch (IOException e) {
            // the missing texture, as in 1.7.10
        }
        this.field_148321_e = field_148317_a.getTextureManager().getDynamicTextureLocation("texturepackicon", icon);
    }

    @Override
    protected String func_148311_a() {
        try {
            var about = (PackMetadataSection) field_148320_d.getPackMetadata(field_148317_a.getResourcePackRepository().rprMetadataSerializer, "pack");
            if (about != null) return about.func_152805_a().getFormattedText();
        } catch (IOException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Gui").error("Couldn't load metadata info", e);
        }
        return EnumChatFormatting.RED + "Missing pack.mcmeta :(";
    }

    @Override
    protected boolean func_148309_e() {
        return false;
    }

    @Override
    protected boolean func_148308_f() {
        return false;
    }

    @Override
    protected boolean func_148314_g() {
        return false;
    }

    @Override
    protected boolean func_148307_h() {
        return false;
    }

    @Override
    protected String func_148312_b() {
        return "Default";
    }

    @Override
    protected void func_148313_c() {
        field_148317_a.getTextureManager().bindTexture(field_148321_e);
    }

    @Override
    protected boolean func_148310_d() {
        return false;
    }
}
