package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The 1.16.5 client resource API the forward tables translate (texture animation metadata, languages, skins, sounds, splashes, model bakery statics):
 * a 1.16 jar's access, run through the whole 1.16.5 chain, must reach the layer's helper with the helper's descriptor.
 */
class ClientResourceRows1165Test {
    static final String CLIENT = "org/kylepitcock/legacyconnector/v1_16_5/client/";
    static final String STAGE_C = "org/kylepitcock/legacyconnector/v1_19_2/migrate/";

    private static ClassNode modClass(MethodNode m) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/ClientThing";
        node.superName = "java/lang/Object";
        node.methods.add(m);
        return node;
    }

    /** The method's instructions after the 1.16.5 chain, as "owner.name desc" of each call and field access. */
    static List<String> migrated(AbstractInsnNode... body) {
        return migrated("1.16.5", body);
    }

    /** The method's instructions after the chain of {@code source}, as "owner.name desc" of each call and field access. */
    static List<String> migrated(String source, AbstractInsnNode... body) {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "run", "()V", null, null);
        for (AbstractInsnNode in : body) m.instructions.add(in);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 10;
        m.maxLocals = 10;
        ClassNode node = modClass(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        return Arrays.stream(m.instructions.toArray()).map(in -> {
            if (in instanceof MethodInsnNode c) return c.owner + "." + c.name + c.desc;
            if (in instanceof FieldInsnNode f) return f.owner + "." + f.name + ":" + f.desc;
            return null;
        }).filter(s -> s != null).toList();
    }

    static MethodInsnNode call(int op, String owner, String name, String desc) {
        return new MethodInsnNode(op, owner, name, desc, op == Opcodes.INVOKEINTERFACE);
    }

    @Test
    void staticDefinitionsAreReadAndReplacedThroughTheLayersMap() {
        String bakery = "net/minecraft/client/resources/model/ModelBakery";
        List<String> calls = migrated(new FieldInsnNode(Opcodes.GETSTATIC, bakery, "STATIC_DEFINITIONS", "Ljava/util/Map;"),
                new FieldInsnNode(Opcodes.PUTSTATIC, bakery, "STATIC_DEFINITIONS", "Ljava/util/Map;"));
        assertEquals(List.of(CLIENT + "RemovedFields1165.staticDefinitions()Ljava/util/Map;",
                CLIENT + "RemovedFields1165.setStaticDefinitions(Ljava/util/Map;)V"), calls);
    }

    @Test
    void animationMetadataGettersReachTheHelpers() {
        String a = "net/minecraft/client/resources/metadata/animation/";
        String h = CLIENT + "ClientResources1165.";
        assertEquals(List.of(h + "frameTime(L" + a + "AnimationFrame;)I"),
                migrated(call(Opcodes.INVOKEVIRTUAL, a + "AnimationFrame", "getTime", "()I")));
        assertEquals(List.of(h + "frameTimeUnknown(L" + a + "AnimationFrame;)Z"),
                migrated(call(Opcodes.INVOKEVIRTUAL, a + "AnimationFrame", "isTimeUnknown", "()Z")));
        // the Pair-shaped frame size lasted until 1.19.2: stage C translates it for every source version up to 1.19.2
        for (String source : List.of("1.16.5", "1.18.2", "1.19.2")) {
            assertEquals(List.of(STAGE_C + "ClientResources1192.frameSize(L" + a + "AnimationMetadataSection;II)Lcom/mojang/datafixers/util/Pair;"),
                    migrated(source, call(Opcodes.INVOKEVIRTUAL, a + "AnimationMetadataSection", "getFrameSize", "(II)Lcom/mojang/datafixers/util/Pair;")),
                    source);
        }
    }

    @Test
    void languageListApiReachesTheHelpers() {
        String l = "net/minecraft/client/resources/language/";
        String meta = "net/minecraft/client/resources/metadata/language/";
        String h = STAGE_C + "Languages1192.";
        assertEquals(List.of(h + "languages(L" + l + "LanguageManager;)Ljava/util/SortedSet;"),
                migrated(call(Opcodes.INVOKEVIRTUAL, l + "LanguageManager", "getLanguages", "()Ljava/util/SortedSet;")));
        assertEquals(List.of(h + "loadFrom(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;)L" + l + "ClientLanguage;"),
                migrated(call(Opcodes.INVOKESTATIC, l + "ClientLanguage", "loadFrom",
                        "(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;)L" + l + "ClientLanguage;")));
        assertEquals(List.of(h + "sectionLanguages(L" + meta + "LanguageMetadataSection;)Ljava/util/Collection;"),
                migrated(call(Opcodes.INVOKEVIRTUAL, meta + "LanguageMetadataSection", "getLanguages", "()Ljava/util/Collection;")));
        // the section serializer is gone (1.19.3 reads the section through LanguageMetadataSection.TYPE): a stand-in answers as that type
        assertEquals(List.of(STAGE_C + "LanguageMetadataSectionSerializer1192.instance()L" + STAGE_C + "LanguageMetadataSectionSerializer1192;"),
                migrated(new FieldInsnNode(Opcodes.GETSTATIC, meta + "LanguageMetadataSection", "SERIALIZER",
                        "L" + meta + "LanguageMetadataSectionSerializer;")));
    }

    @Test
    void splashTextReachesTheHelper() {
        String s = "net/minecraft/client/resources/SplashManager";
        assertEquals(List.of(STAGE_C + "Splashes1192.splash(L" + s + ";)Ljava/lang/String;"),
                migrated(call(Opcodes.INVOKEVIRTUAL, s, "getSplash", "()Ljava/lang/String;")));
    }

    @Test
    void defaultSkinsReachTheHelpers() {
        String d = "net/minecraft/client/resources/DefaultPlayerSkin";
        String rl = "Lnet/minecraft/resources/ResourceLocation;";
        assertEquals(List.of(STAGE_C + "DefaultSkins1192.steve()" + rl, STAGE_C + "DefaultSkins1192.alex()" + rl,
                        STAGE_C + "DefaultSkins1192.isAlexDefault(Ljava/util/UUID;)Z"),
                migrated(new FieldInsnNode(Opcodes.GETSTATIC, d, "STEVE_SKIN_LOCATION", rl), new FieldInsnNode(Opcodes.GETSTATIC, d, "ALEX_SKIN_LOCATION", rl),
                        call(Opcodes.INVOKESTATIC, d, "isAlexDefault", "(Ljava/util/UUID;)Z")));
    }

    @Test
    void skinCallbackApiReachesTheHelpers() {
        String sm = "net/minecraft/client/resources/SkinManager";
        String mpt = "com/mojang/authlib/minecraft/MinecraftProfileTexture";
        String legacyCb = "L" + sm + "$SkinTextureCallback;";
        String d = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";
        String cb = "L" + d + "LegacySkinTextureCallback;";
        for (String source : List.of("1.16.5", "1.19.2")) {
            assertEquals(List.of(d + "LegacySkins.registerSkins(L" + sm + ";Lcom/mojang/authlib/GameProfile;" + cb + "Z)V",
                            d + "LegacySkins.registerTexture(L" + sm + ";L" + mpt + ";L" + mpt + "$Type;" + cb + ")Lnet/minecraft/resources/ResourceLocation;",
                            d + "LegacySkins.skinsDirectory(L" + sm + ";)Ljava/io/File;"),
                    migrated(source, call(Opcodes.INVOKEVIRTUAL, sm, "registerSkins", "(Lcom/mojang/authlib/GameProfile;" + legacyCb + "Z)V"),
                            call(Opcodes.INVOKEVIRTUAL, sm, "registerTexture", "(L" + mpt + ";L" + mpt + "$Type;" + legacyCb + ")Lnet/minecraft/resources/ResourceLocation;"),
                            new FieldInsnNode(Opcodes.GETFIELD, sm, "skinsDirectory", "Ljava/io/File;")),
                    source);
        }
    }
}
