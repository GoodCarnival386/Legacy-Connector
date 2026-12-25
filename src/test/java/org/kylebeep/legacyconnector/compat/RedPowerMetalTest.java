package org.kylebeep.legacyconnector.compat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.compat.mods.redpower.RedPowerCopper;

/** Only the mod's own metals are opened to other mods' ingots (the class of the ingot decides), and only for the same metal. */
class RedPowerMetalTest {
    @Test
    void theItemOfAnotherModIsNoStandIn() throws Exception {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        Item tin = new Item(), copper = new Item();
        // the mod's own item, by its package
        Item own = (Item) new ClassLoader(getClass().getClassLoader()) {
            Class<?> make() {
                var w = new org.objectweb.asm.ClassWriter(org.objectweb.asm.ClassWriter.COMPUTE_FRAMES);
                String base = Item.class.getName().replace('.', '/');
                w.visit(org.objectweb.asm.Opcodes.V21, org.objectweb.asm.Opcodes.ACC_PUBLIC, "eloraam/core/TestIngot", null, base, null);
                var m = w.visitMethod(org.objectweb.asm.Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
                m.visitVarInsn(org.objectweb.asm.Opcodes.ALOAD, 0);
                m.visitMethodInsn(org.objectweb.asm.Opcodes.INVOKESPECIAL, base, "<init>", "()V", false);
                m.visitInsn(org.objectweb.asm.Opcodes.RETURN);
                m.visitMaxs(1, 1);
                w.visitEnd();
                byte[] b = w.toByteArray();
                return defineClass("eloraam.core.TestIngot", b, 0, b.length);
            }
        }.make().getConstructor().newInstance();
        OreDictionary.registerOre("ingotTin", new ItemStack(own));
        OreDictionary.registerOre("ingotTin", new ItemStack(tin));
        OreDictionary.registerOre("ingotCopper", new ItemStack(copper));
        assertTrue(RedPowerCopper.sameMetal(new ItemStack(own), new ItemStack(own)));
        assertTrue(RedPowerCopper.sameMetal(new ItemStack(tin), new ItemStack(own)));
        assertFalse(RedPowerCopper.sameMetal(new ItemStack(copper), new ItemStack(own)));
        assertFalse(RedPowerCopper.sameMetal(new ItemStack(own), new ItemStack(tin)));
        assertFalse(RedPowerCopper.sameMetal(null, new ItemStack(own)));
    }
}
