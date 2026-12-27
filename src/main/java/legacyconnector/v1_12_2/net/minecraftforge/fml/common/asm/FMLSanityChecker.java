package legacyconnector.v1_12_2.net.minecraftforge.fml.common.asm;

import java.io.File;

/**
 * FML's launch check of its own and Minecraft's jar signatures; there is no such jar here to check, so only the location is left. Mods with a
 * loading screen of their own open that file as a resource pack.
 */
public class FMLSanityChecker {
    /** Forge's own jar. */
    public static File fmlLocation = org.kylebeep.legacyconnector.core.ForgeContainers.forge();
}
