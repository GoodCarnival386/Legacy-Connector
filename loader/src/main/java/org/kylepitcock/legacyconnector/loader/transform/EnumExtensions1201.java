package org.kylepitcock.legacyconnector.loader.transform;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Forge 1.20.1 extended some enums at run time ({@code Rarity.create("PITY", ChatFormatting.GREEN)}, an {@code IExtensibleEnum}); NeoForge 1.21.1 adds enum
 * constants only through a file the mod declares ({@code enumExtensions} in {@code neoforge.mods.toml}), read before the enum class loads. The 1.20.1 calls
 * with constant arguments are found in the jar and declared that way: a constant {@code <MODID>_<NAME>} named {@code modid:name} (NeoForge's naming rules), its
 * constructor arguments in an {@code EnumProxy} field of a generated holder class. At run time the call answers that constant
 * ({@code RoundCompat.createRarity}) and {@code name()} the 1.20.1 name, which mods build registry names from (Industrial Foregoing's black hole units: one
 * per rarity, all of them "uncommon" when the custom rarities fell back to the nearest vanilla one).
 *
 * <p>Only {@code Rarity.create(String, ChatFormatting)} with a constant name and a {@code ChatFormatting} constant: a computed name or the style-function
 * form keep the nearest vanilla rarity.
 */
final class EnumExtensions1201 {
    static final String RARITY = "net/minecraft/world/item/Rarity";
    static final String RARITY_CREATE_DESC = "(Ljava/lang/String;Lnet/minecraft/ChatFormatting;)Lnet/minecraft/world/item/Rarity;";
    static final String RESOURCE = "META-INF/legacyconnector_enumextensions.json";
    private static final String PROXY = "net/neoforged/fml/common/asm/enumextension/EnumProxy";

    /** One constant to add: the 1.20.1 name and the {@code ChatFormatting} constant's field name. */
    record Rarity(String name, String color) {}

    /** What a jar declares: the constants and the package of the first class that creates one (the holder class goes there). */
    record Found(Map<String, Rarity> rarities, String pkg) {
        boolean isEmpty() {
            return rarities.isEmpty();
        }
    }

    private EnumExtensions1201() {}

    static Found scan(List<ClassNode> nodes) {
        Map<String, Rarity> out = new LinkedHashMap<>();
        String pkg = null;
        for (ClassNode n : nodes) {
            for (MethodNode m : n.methods) {
                if (m.instructions == null) continue;
                for (AbstractInsnNode in : m.instructions) {
                    if (!(in instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESTATIC || !RARITY.equals(call.owner)
                            || !"create".equals(call.name) || !RARITY_CREATE_DESC.equals(call.desc)) continue;
                    AbstractInsnNode color = real(in.getPrevious());
                    AbstractInsnNode name = color == null ? null : real(color.getPrevious());
                    if (!(color instanceof FieldInsnNode f) || f.getOpcode() != Opcodes.GETSTATIC || !"net/minecraft/ChatFormatting".equals(f.owner)) continue;
                    if (!(name instanceof LdcInsnNode l) || !(l.cst instanceof String s) || !s.matches("[A-Za-z][A-Za-z0-9_]*")) continue;
                    out.putIfAbsent(s.toUpperCase(Locale.ROOT), new Rarity(s, f.name));
                    if (pkg == null) pkg = n.name.contains("/") ? n.name.substring(0, n.name.lastIndexOf('/') + 1) : "";
                }
            }
        }
        return new Found(out, pkg);
    }

    private static AbstractInsnNode real(AbstractInsnNode i) {
        while (i != null && i.getOpcode() < 0) i = i.getPrevious();
        return i;
    }

    /** The constant's Java name: NeoForge wants it prefixed by the mod id. */
    static String constantName(String modId, String name) {
        return modId.toUpperCase(Locale.ROOT) + "_" + name.toUpperCase(Locale.ROOT);
    }

    static String holderClass(Found f) {
        return f.pkg() + "LcEnumExtensions";
    }

    static String json(String modId, Found f) {
        StringBuilder b = new StringBuilder("{\n  \"entries\": [");
        int i = 0;
        for (Rarity r : f.rarities().values()) {
            if (i > 0) b.append(',');
            b.append("\n    {\"enum\": \"").append(RARITY).append("\", \"name\": \"").append(constantName(modId, r.name()))
                    .append("\", \"constructor\": \"(ILjava/lang/String;Lnet/minecraft/ChatFormatting;)V\", \"parameters\": {\"class\": \"")
                    .append(holderClass(f)).append("\", \"field\": \"R").append(i).append("\"}}");
            i++;
        }
        return b.append("\n  ]\n}\n").toString();
    }

    /** The holder class: {@code public static final EnumProxy<Rarity> R0 = new EnumProxy(Rarity.class, -1, "modid:name", ChatFormatting.X)}, ... */
    static byte[] holder(String modId, Found f) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER | Opcodes.ACC_SYNTHETIC;
        c.name = holderClass(f);
        c.superName = "java/lang/Object";
        MethodNode clinit = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        int i = 0;
        for (Rarity r : f.rarities().values()) {
            String field = "R" + i++;
            c.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL, field, "L" + PROXY + ";", null, null);
            clinit.visitTypeInsn(Opcodes.NEW, PROXY);
            clinit.visitInsn(Opcodes.DUP);
            clinit.visitLdcInsn(org.objectweb.asm.Type.getObjectType(RARITY));
            clinit.visitInsn(Opcodes.ICONST_3);
            clinit.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
            clinit.visitInsn(Opcodes.DUP);
            clinit.visitInsn(Opcodes.ICONST_0);
            clinit.visitInsn(Opcodes.ICONST_M1); // the index: NeoForge assigns it (@IndexedEnum)
            clinit.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", "(I)Ljava/lang/Integer;", false);
            clinit.visitInsn(Opcodes.AASTORE);
            clinit.visitInsn(Opcodes.DUP);
            clinit.visitInsn(Opcodes.ICONST_1);
            clinit.visitLdcInsn(modId + ":" + r.name().toLowerCase(Locale.ROOT));
            clinit.visitInsn(Opcodes.AASTORE);
            clinit.visitInsn(Opcodes.DUP);
            clinit.visitInsn(Opcodes.ICONST_2);
            clinit.visitFieldInsn(Opcodes.GETSTATIC, "net/minecraft/ChatFormatting", r.color(), "Lnet/minecraft/ChatFormatting;");
            clinit.visitInsn(Opcodes.AASTORE);
            clinit.visitMethodInsn(Opcodes.INVOKESPECIAL, PROXY, "<init>", "(Ljava/lang/Class;[Ljava/lang/Object;)V", false);
            clinit.visitFieldInsn(Opcodes.PUTSTATIC, c.name, field, "L" + PROXY + ";");
        }
        clinit.visitInsn(Opcodes.RETURN);
        c.methods.add(clinit);
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                return "java/lang/Object";
            }
        };
        c.accept(w);
        return w.toByteArray();
    }

    private static final Pattern MOD_ID = Pattern.compile("(?m)^\\s*modId\\s*=\\s*\"([^\"]+)\"");

    /** The first mod id of a {@code neoforge.mods.toml}, or null. */
    static String firstModId(String toml) {
        Matcher m = MOD_ID.matcher(toml);
        return m.find() ? m.group(1) : null;
    }

    /** The toml with {@code enumExtensions} added to the first {@code [[mods]]} entry (right after its modId line). */
    static String declare(String toml) {
        Matcher m = MOD_ID.matcher(toml);
        if (!m.find()) return toml;
        String nl = toml.contains("\r\n") ? "\r\n" : "\n";
        int end = toml.indexOf('\n', m.end());
        if (end < 0) return toml + nl + "enumExtensions=\"" + RESOURCE + "\"" + nl;
        return toml.substring(0, end + 1) + "enumExtensions=\"" + RESOURCE + "\"" + nl + toml.substring(end + 1);
    }

    static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    /** For the notes: one line per jar. */
    static List<String> describe(String modId, Found f) {
        List<String> out = new ArrayList<>();
        for (Rarity r : f.rarities().values()) out.add(constantName(modId, r.name()) + " (" + r.color() + ")");
        return out;
    }
}
