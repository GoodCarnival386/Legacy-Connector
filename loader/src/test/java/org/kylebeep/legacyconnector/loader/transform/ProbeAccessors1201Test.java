package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.ACC_ABSTRACT;
import static org.objectweb.asm.Opcodes.ACC_INTERFACE;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.ACC_STATIC;
import static org.objectweb.asm.Opcodes.V17;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Mixin accessors and invokers of 1.19.2 and 1.20.1 mods whose member 1.21.1 retyped, renamed or moved: without a row the member was dropped and the mod
 * stopped where it called it (the offline link check named them).
 */
class ProbeAccessors1201Test {
    private static MethodNode gen(ClassNode c, int access, String kind, String method, String desc, String value) {
        MethodNode m = new MethodNode(access, method, desc, null, null);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/" + kind + ";");
        if (value != null) a.values = new ArrayList<>(List.of("value", value));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        c.methods.add(m);
        return m;
    }

    private static ClassNode iface() {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        c.name = "test/Accessor";
        c.superName = "java/lang/Object";
        return c;
    }

    @Test
    void theChildrenOfACompositeLootEntryAreAnArray() {
        ClassNode c = iface();
        String desc = "()[Lnet/minecraft/world/level/storage/loot/entries/LootPoolEntryContainer;";
        gen(c, ACC_PUBLIC | ACC_ABSTRACT, "Accessor", "mod_getChildren", desc, "children");
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertEquals(1, Mixin1201.standInRetypedAccessors(c, "net/minecraft/world/level/storage/loot/entries/CompositeEntryBase", new Mc1201Hierarchy(), Mc1201Tables.get(), st));
        assertTrue(st.retypedAccessors.get(c.name + ".mod_getChildren" + desc).toString().contains("compositeChildren"));
    }

    @Test
    void theStaticBeaconEffectsSetterGoesToTheHelper() {
        ClassNode c = iface();
        String desc = "([[Lnet/minecraft/world/effect/MobEffect;)V";
        MethodNode m = gen(c, ACC_PUBLIC | ACC_STATIC, "Accessor", "mod$setBeaconEffects", desc, "BEACON_EFFECTS");
        m.instructions.add(new InsnNode(org.objectweb.asm.Opcodes.RETURN));
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertTrue(Mixin1201.standInRemovedStaticMember(m, "net/minecraft/world/level/block/entity/BeaconBlockEntity", c.name, st, Mc1201Tables.get()));
        assertTrue(st.standIns.get(c.name + "." + m.name + desc).endsWith("Round17Compat#setBeaconEffects"), st.standIns.toString());
    }

    @Test
    void anInvokerTakesTheRowOfASuperClassOfItsTarget() {
        ClassNode c = iface();
        MethodNode m = gen(c, ACC_PUBLIC | ACC_ABSTRACT, "Invoker", "callOnLeashDistance", "(F)V", null);
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertTrue(Mixin1201.standInRemovedInstanceInvoker(m, "net/minecraft/world/entity/PathfinderMob", c.name, st, Mc1201Tables.get(), new Mc1201Hierarchy()));
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/CallGaps1201|onLeashDistance|(Lnet/minecraft/world/entity/Mob;F)V",
                st.instanceStandIns.get(c.name + ".callOnLeashDistance(F)V"));
    }

    @Test
    void the1192PackFolderIsAFile() {
        ClassNode c = iface();
        gen(c, ACC_PUBLIC | ACC_ABSTRACT, "Accessor", "getFolder", "()Ljava/io/File;", null);
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertEquals(1, Mixin1201.standInRetypedAccessors(c, "net/minecraft/server/packs/repository/FolderRepositorySource", new Mc1201Hierarchy(),
                Mc1201Tables.forSource("1.19.2"), st));
    }

    @Test
    void the1192StructurePlacementsComeFromTheLevel() {
        ClassNode c = iface();
        MethodNode m = gen(c, ACC_PUBLIC | ACC_ABSTRACT, "Accessor", "getPlacementsForStructure", "()Ljava/util/Map;", "placementsForStructure");
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertTrue(Mixin1201.standInRemovedInstanceAccessor(m, "net/minecraft/world/level/chunk/ChunkGenerator", c.name, st, Mc1201Tables.forSource("1.19.2")));
        assertNotNull(st.instanceStandIns.get(c.name + "." + m.name + m.desc));
    }

    @Test
    void anAccessorOfAMemberTheStandInInheritsTargetsTheGameClass() {
        String standIn = "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyMeleeAttackGoal";
        ClassNode c = iface();
        gen(c, ACC_PUBLIC | ACC_ABSTRACT, "Accessor", "setCooldown", "(I)V", "ticksUntilNextAttack");
        assertEquals("net/minecraft/world/entity/ai/goal/MeleeAttackGoal", Mixin1201.accessedGameClass(c, standIn, new Mc1201Hierarchy()));
        gen(c, ACC_PUBLIC | ACC_ABSTRACT, "Accessor", "getOther", "()I", "noSuchField");
        org.junit.jupiter.api.Assertions.assertNull(Mixin1201.accessedGameClass(c, standIn, new Mc1201Hierarchy()));
    }
}
