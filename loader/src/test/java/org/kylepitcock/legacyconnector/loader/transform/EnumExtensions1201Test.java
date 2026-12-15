package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** 1.20.1 {@code Rarity.create} calls with constant arguments become NeoForge enum extension entries of the jar. */
class EnumExtensions1201Test implements Opcodes {
    private static ClassNode creating(String cls, String... namesAndColors) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = cls;
        n.superName = "java/lang/Object";
        MethodNode clinit = new MethodNode(ACC_STATIC, "<clinit>", "()V", null, null);
        for (int i = 0; i + 1 < namesAndColors.length; i += 2) {
            clinit.instructions.add(new LdcInsnNode(namesAndColors[i]));
            clinit.instructions.add(new FieldInsnNode(GETSTATIC, "net/minecraft/ChatFormatting", namesAndColors[i + 1], "Lnet/minecraft/ChatFormatting;"));
            clinit.instructions.add(new MethodInsnNode(INVOKESTATIC, EnumExtensions1201.RARITY, "create", EnumExtensions1201.RARITY_CREATE_DESC, false));
            clinit.instructions.add(new org.objectweb.asm.tree.InsnNode(POP));
        }
        clinit.instructions.add(new org.objectweb.asm.tree.InsnNode(RETURN));
        n.methods.add(clinit);
        return n;
    }

    @Test
    void constantRaritiesAreDeclaredWithTheModPrefix() {
        EnumExtensions1201.Found f = EnumExtensions1201.scan(List.of(creating("m/core/ModuleCore", "PITY", "GREEN", "SIMPLE", "AQUA", "PITY", "GREEN")));
        assertEquals(2, f.rarities().size(), "one constant per name");
        assertEquals("m/core/LcEnumExtensions", EnumExtensions1201.holderClass(f));

        JsonObject json = JsonParser.parseString(EnumExtensions1201.json("mymod", f)).getAsJsonObject();
        var entries = json.getAsJsonArray("entries");
        assertEquals(2, entries.size());
        JsonObject first = entries.get(0).getAsJsonObject();
        assertEquals("net/minecraft/world/item/Rarity", first.get("enum").getAsString());
        assertEquals("MYMOD_PITY", first.get("name").getAsString());
        assertEquals("(ILjava/lang/String;Lnet/minecraft/ChatFormatting;)V", first.get("constructor").getAsString());
        assertEquals("m/core/LcEnumExtensions", first.getAsJsonObject("parameters").get("class").getAsString());
        assertEquals("R0", first.getAsJsonObject("parameters").get("field").getAsString());

        ClassNode holder = new ClassNode();
        new ClassReader(EnumExtensions1201.holder("mymod", f)).accept(holder, 0);
        assertEquals(2, holder.fields.size());
        assertEquals("Lnet/neoforged/fml/common/asm/enumextension/EnumProxy;", holder.fields.get(0).desc);
        boolean namespaced = false;
        for (var in : holder.methods.get(0).instructions) if (in instanceof LdcInsnNode l && "mymod:pity".equals(l.cst)) namespaced = true;
        assertTrue(namespaced, "the name argument carries the mod id (NeoForge's @NamedEnum rule)");
    }

    @Test
    void aComputedNameIsNotDeclared() {
        ClassNode n = creating("m/A");
        MethodNode m = n.methods.get(0);
        m.instructions.clear();
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETSTATIC, "net/minecraft/ChatFormatting", "RED", "Lnet/minecraft/ChatFormatting;"));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, EnumExtensions1201.RARITY, "create", EnumExtensions1201.RARITY_CREATE_DESC, false));
        assertTrue(EnumExtensions1201.scan(List.of(n)).isEmpty());
    }

    @Test
    void theTomlDeclaresTheFileInTheFirstModEntry() {
        String toml = "modLoader=\"javafml\"\n[[mods]]\nmodId=\"mymod\"\nversion=\"1\"\n[[dependencies.mymod]]\nmodId=\"neoforge\"\n";
        assertEquals("mymod", EnumExtensions1201.firstModId(toml));
        String out = EnumExtensions1201.declare(toml);
        assertTrue(out.contains("modId=\"mymod\"\nenumExtensions=\"" + EnumExtensions1201.RESOURCE + "\"\nversion"), out);
        assertEquals(1, out.split("enumExtensions").length - 1);
        assertNull(EnumExtensions1201.firstModId("modLoader=\"javafml\"\n"));
    }
}
