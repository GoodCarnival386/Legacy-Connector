package net.minecraftforge.fml.common.asm.transformers.deobf;

import org.objectweb.asm.commons.Remapper;

/**
 * FML's notch -> SRG remapper. Legacy mod classes already use SRG names and Minecraft's classes are not present while
 * coremod transformers run, so every mapping is the identity.
 */
public class FMLDeobfuscatingRemapper extends Remapper {
    // The staging loader provides deobfuscated class names, so Forge's class-name map starts empty.
    // Some original transformers read the exact BiMap reflectively for both directions.
    private final com.google.common.collect.BiMap<String, String> classNameBiMap = com.google.common.collect.HashBiMap.create();
    // Read reflectively by CodeChickenLib's ObfMapping; empty because every name here is already SRG.
    private java.util.Map<String, java.util.Map<String, String>> rawFieldMaps = new java.util.HashMap<>();
    private java.util.Map<String, java.util.Map<String, String>> rawMethodMaps = new java.util.HashMap<>();

    public static final FMLDeobfuscatingRemapper INSTANCE = new FMLDeobfuscatingRemapper();

    @Override
    public String map(String typeName) {
        return mapClass(typeName, classNameBiMap);
    }

    /**
     * Set by the loader (class name in SRG form to its notch name, or null): FML's real remapper unmaps to the obfuscated names, and a transformer that
     * matches the class it is shown by those names (Galacticraft's, which builds its name table from this in its constructor) finds nothing when this is identity.
     */
    public static volatile java.util.function.UnaryOperator<String> mcc$unmapper;

    public String unmap(String typeName) {
        java.util.function.UnaryOperator<String> notch = mcc$unmapper;
        if (notch != null) {
            String obf = notch.apply(typeName);
            if (obf != null) return obf;
        }
        return mapClass(typeName, classNameBiMap.inverse());
    }

    private static String mapClass(String typeName, java.util.Map<String, String> mappings) {
        String mapped = mappings.get(typeName);
        if (mapped != null) return mapped;
        int inner = typeName.lastIndexOf('$');
        return inner < 0 ? typeName : mapClass(typeName.substring(0, inner), mappings) + typeName.substring(inner);
    }

    @Override
    public String mapMethodName(String owner, String name, String desc) {
        return name;
    }

    @Override
    public String mapFieldName(String owner, String name, String desc) {
        return name;
    }

    public String getStaticFieldType(String oldType, String oldName, String newType, String newName) {
        return null;
    }
}
