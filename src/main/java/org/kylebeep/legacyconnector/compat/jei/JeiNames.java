package org.kylebeep.legacyconnector.compat.jei;

import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

/**
 * The namespace of this layer's JEI plugins and of the categories no mod owns. EMI beside the real JEI calls no JEI plugin, and shows no JEI category, whose
 * namespace is a mod with an EMI plugin (its JEMI, {@code JemiUtil.getHandledMods}). This layer has one, which leaves that case to JEI: under the layer's own
 * name the old mods' recipes would be in neither viewer. On EMI alone, or with JEI emulated on EMI, the EMI plugin shows them and the name stays.
 */
final class JeiNames {
    private static final String OWN = "legacyconnector", BESIDE_EMI = "legacyconnector_jei";

    private JeiNames() {}

    static String namespace(Predicate<String> loaded) {
        return loaded.test("emi") && !Jei1122Host.onEmi(loaded) ? BESIDE_EMI : OWN;
    }

    private static String namespace() {
        var mods = ModList.get();
        return mods == null ? OWN : namespace(mods::isLoaded);
    }

    static ResourceLocation plugin(String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace(), path);
    }

    /** The namespace of a category: its mod's, else the one of this layer that the viewer takes. */
    static String category(String namespace) {
        return OWN.equals(namespace) ? namespace() : namespace;
    }
}
