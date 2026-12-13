package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * #531 (Electroblob's Wizardry Redux): an arcane workbench block entity that extends {@code BaseContainerBlockEntity} lacks 1.21.1's abstract
 * {@code getItems()}/{@code setItems(NonNullList)}; the class gets both. #519 and #539: call rows for AdvancementTab.getAdvancement, MobBucketItem.getFishType and
 * PotionUtils.addPotionTooltip(List, List, float).
 */
class Round539531Test implements Opcodes {
    private static final String BCBE = "net/minecraft/world/level/block/entity/BaseContainerBlockEntity";

    private static ClassNode cls(String name, String sup) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = sup;
        return n;
    }

    private static MethodNode find(ClassNode n, String name, String desc) {
        return n.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).findFirst().orElse(null);
    }

    private static void apply(ClassNode n) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
    }

    @Test
    void containerBlockEntityGetsItemsMethods() {
        ClassNode n = cls("mod/Workbench", BCBE);
        apply(n);
        MethodNode get = find(n, "getItems", "()Lnet/minecraft/core/NonNullList;");
        assertNotNull(get);
        assertNotNull(find(n, "setItems", "(Lnet/minecraft/core/NonNullList;)V"));
        boolean helper = false;
        for (var in : get.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.endsWith("migrate/ContainerItemsCompat") && c.name.equals("items")) helper = true;
        }
        assertEquals(true, helper);
    }

    @Test
    void ownItemsMethodsAreKept() {
        ClassNode n = cls("mod/Workbench", BCBE);
        n.methods.add(new MethodNode(ACC_PROTECTED, "getItems", "()Lnet/minecraft/core/NonNullList;", null, null));
        apply(n);
        assertEquals(1, n.methods.stream().filter(m -> m.name.equals("getItems")).count());
    }

    @Test
    void otherBlockEntitiesAreLeftAlone() {
        ClassNode n = cls("mod/Plain", "net/minecraft/world/level/block/entity/BlockEntity");
        apply(n);
        assertNull(find(n, "getItems", "()Lnet/minecraft/core/NonNullList;"));
    }

    @Test
    void callRowsExist() throws Exception {
        try (var in = ForwardStage.D_1201.open("mc-calls.tsv")) {
            String t = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            org.junit.jupiter.api.Assertions.assertTrue(t.contains("AdvancementTab\tgetAdvancement\t()Lnet/minecraft/advancements/AdvancementHolder;\tRoundCompat\ttabAdvancement"));
            org.junit.jupiter.api.Assertions.assertTrue(t.contains("MobBucketItem\tgetFishType\t()Lnet/minecraft/world/entity/EntityType;\tRoundCompat\tfishType"));
        }
    }
}
