package legacyconnector.v1_6_4.net.minecraftforge.client.event;

import legacyconnector.v1_6_4.net.minecraft.client.texturepacks.ITexturePack;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event;

/** Forge 1.4.7 and 1.5.2: a texture was loaded, named by the path the mod asked for. Mods paint tiles into their sheet then ({@code SheetWrites147} posts it). */
public class TextureLoadEvent extends Event {
    public final String texture;
    public final ITexturePack pack;

    public TextureLoadEvent(String texture, ITexturePack pack) {
        this.texture = texture;
        this.pack = pack;
    }
}
