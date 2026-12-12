package cpw.mods.fml.common.asm.transformers.deobf;

import org.objectweb.asm.commons.Remapper;

/**
 * FML's notch -> SRG remapper. Legacy mod classes already use SRG names and Minecraft's classes are not present while
 * coremod transformers run, so every mapping is the identity.
 */
public class FMLDeobfuscatingRemapper extends Remapper {
    // Read reflectively by CodeChickenLib's ObfMapping; empty because every name here is already SRG.
    private java.util.Map<String, java.util.Map<String, String>> rawFieldMaps = new java.util.HashMap<>();
    private java.util.Map<String, java.util.Map<String, String>> rawMethodMaps = new java.util.HashMap<>();

    private final com.google.common.collect.BiMap<String, String> classNameBiMap = com.google.common.collect.HashBiMap.create();
    // The rest of Forge's private state, read reflectively by coremods that build their own name maps (BetterQuestPopup's
    // MyAsmNameRemapper reads classLoader once and retries on every class while it is missing). Empty: every name is already SRG.
    private net.minecraft.launchwrapper.LaunchClassLoader classLoader = net.minecraft.launchwrapper.Launch.classLoader;
    private java.util.Map<String, java.util.Map<String, String>> fieldNameMaps = new java.util.HashMap<>();
    private java.util.Map<String, java.util.Map<String, String>> methodNameMaps = new java.util.HashMap<>();
    private java.util.Map<String, java.util.Map<String, String>> fieldDescriptions = new java.util.HashMap<>();
    private java.util.Set<String> negativeCacheMethods = new java.util.HashSet<>();
    private java.util.Set<String> negativeCacheFields = new java.util.HashSet<>();

    public static final FMLDeobfuscatingRemapper INSTANCE = new FMLDeobfuscatingRemapper();

    @Override
    public String map(String typeName) {
        return typeName;
    }

    public String unmap(String typeName) {
        return typeName;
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
