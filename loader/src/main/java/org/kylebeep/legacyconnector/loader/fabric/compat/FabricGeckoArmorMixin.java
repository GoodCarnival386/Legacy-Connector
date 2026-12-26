package org.kylebeep.legacyconnector.loader.fabric.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

/**
 * GeckoLib 3 for Fabric 1.16.5 draws armour from a mixin into the armour layer. In 1.21.1 it asks Fabric API 1.16's item interface, which no item has
 * here, for every piece of armour anybody wears (vanilla armour too), and the texture method it hooks is gone. Its injections are taken off; the layer
 * draws the armour of its {@code ArmorProvider} items through Fabric API's armour renderer instead (runtime {@code compat.fabric.GeckoArmor}).
 * The builds for 1.18.2 and 1.19.2 carry the mixin too, asking methods of theirs that answer the default: their armour renderers are Fabric API's own.
 */
public final class FabricGeckoArmorMixin {
    private static final String MIXIN = "software/bernie/geckolib3/mixins/fabric/MixinArmorFeatureRenderer.class";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";

    private FabricGeckoArmorMixin() {}

    public static byte[] fit(String entry, byte[] data) {
        if (!entry.equals(MIXIN)) return data;
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(node, 0);
        boolean changed = node.methods.removeIf(m -> m.visibleAnnotations != null
                && m.visibleAnnotations.stream().anyMatch(a -> a.desc.equals(INJECT)));
        if (!changed) return data;
        ClassWriter out = new ClassWriter(0);
        node.accept(out);
        return out.toByteArray();
    }
}
