package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** Items of a library's class built with the path of their sheet (Wireless Redstone's, #310). */
class SheetCutterItemsTest implements Opcodes {
    @Test
    void aSheetGivenToAnItemsConstructorIsCut() throws Exception {
        ClassNode c = new ClassNode();
        c.visit(V1_6, ACC_PUBLIC, "a/Proxy", null, "java/lang/Object", null);
        var m = c.visitMethod(ACC_PUBLIC, "init", "()V", null, null);
        m.visitTypeInsn(NEW, "lib/ItemCustomTexture");
        m.visitInsn(DUP);
        m.visitIntInsn(SIPUSH, 6150);
        m.visitInsn(ICONST_1);
        m.visitLdcInsn("/a/Core/wireless1.png");
        m.visitMethodInsn(INVOKESPECIAL, "lib/ItemCustomTexture", "<init>", "(IILjava/lang/String;)V", false);
        m.visitInsn(POP);
        m.visitTypeInsn(NEW, "a/GuiItemList");
        m.visitInsn(DUP);
        m.visitLdcInsn("/a/gui.png");
        m.visitMethodInsn(INVOKESPECIAL, "a/GuiItemList", "<init>", "(Ljava/lang/String;)V", false);
        m.visitInsn(POP);
        m.visitInsn(RETURN);
        SheetCutter cutter = new SheetCutter();
        cutter.scan(List.of(c));
        assertEquals(Set.of("/a/core/wireless1.png"), cutter.sheets());

        var sheet = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        sheet.setRGB(16, 0, 0xFF00FF00);
        var out = new ByteArrayOutputStream();
        ImageIO.write(sheet, "png", out);
        var tiles = cutter.cut(Map.of("a/Core/wireless1.png", out.toByteArray()));
        assertTrue(tiles.containsKey("assets/legacy147/textures/blocks/a_core_wireless1_png/1.png"), tiles.keySet().toString());
        assertEquals(1, tiles.keySet().stream().filter(k -> k.endsWith(".png")).count());
    }

    /** A mod that keeps its sheets in an enum: {@code setTextureFile(Sheet.ITEMS.getTexture())} (#766). A sheet of it that no block or item names is not cut. */
    @Test
    void aSheetHeldByAnEnumConstantIsCut() {
        ClassNode e = new ClassNode();
        e.visit(V1_6, ACC_PUBLIC | ACC_ENUM, "a/Sheet", null, "java/lang/Enum", null);
        var init = e.visitMethod(ACC_STATIC, "<clinit>", "()V", null, null);
        for (String name : List.of("ITEMS", "GUI")) {
            init.visitTypeInsn(NEW, "a/Sheet");
            init.visitInsn(DUP);
            init.visitLdcInsn(name);
            init.visitInsn(ICONST_0);
            init.visitLdcInsn("/a/" + name + "_sheet.png");
            init.visitMethodInsn(INVOKESPECIAL, "a/Sheet", "<init>", "(Ljava/lang/String;ILjava/lang/String;)V", false);
            init.visitFieldInsn(PUTSTATIC, "a/Sheet", name, "La/Sheet;");
        }
        init.visitInsn(RETURN);
        ClassNode c = new ClassNode();
        c.visit(V1_6, ACC_PUBLIC, "a/ItemX", null, "java/lang/Object", null);
        var m = c.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
        m.visitVarInsn(ALOAD, 0);
        m.visitFieldInsn(GETSTATIC, "a/Sheet", "ITEMS", "La/Sheet;");
        m.visitMethodInsn(INVOKEVIRTUAL, "a/Sheet", "getTexture", "()Ljava/lang/String;", false);
        m.visitMethodInsn(INVOKEVIRTUAL, "a/ItemX", "setTextureFile", "(Ljava/lang/String;)V", false);
        m.visitInsn(RETURN);
        SheetCutter cutter = new SheetCutter();
        cutter.scan(List.of(e, c));
        assertEquals(Set.of("/a/items_sheet.png"), cutter.sheets());
    }
}
