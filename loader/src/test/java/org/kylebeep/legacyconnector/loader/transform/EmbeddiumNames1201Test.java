package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Beside Embeddium the old Sodium classes a 1.20.1 mod names are Embeddium's; beside Sodium, or neither, the rows stay as they are. */
class EmbeddiumNames1201Test {
    private static final String OLD = "me/jellysquid/mods/sodium/client/", IMPL = "org/embeddedt/embeddium/impl/", API = "org/embeddedt/embeddium/api/";

    @AfterEach
    void reset() {
        Mc1201Tables.setInstalled(Set.of());
    }

    @Test
    void theOldNamesLeadToEmbeddium() {
        Mc1201Tables.setInstalled(Set.of("embeddium"));
        assertEquals(IMPL + "render/chunk/RenderSection", Mc1201Tables.classOf(OLD + "render/chunk/RenderSection"));
        assertEquals(IMPL + "render/EmbeddiumWorldRenderer", Mc1201Tables.classOf(OLD + "render/SodiumWorldRenderer"));
        assertEquals(API + "render/chunk/BlockRenderContext", Mc1201Tables.classOf(OLD + "render/chunk/compile/pipeline/BlockRenderContext"));
        assertEquals(IMPL + "render/chunk/lists/VisibleChunkCollector", Mc1201Tables.classOf(OLD + "render/chunk/lists/VisibleChunkCollector"), "its own old collector, no stand-in");
        assertEquals(IMPL + "render/chunk/ChunkUpdateType", Mc1201Tables.classOf(OLD + "render/chunk/ChunkUpdateType"));
    }

    /** Every name was read from the two jars (0.3.31 for 1.20.1, 1.0.15 for 1.21.1). */
    @Test
    void theSettingsClassesLeadToEmbeddiumsOwn() {
        Mc1201Tables.setInstalled(Set.of("embeddium"));
        assertEquals(IMPL + "Embeddium", Mc1201Tables.classOf(OLD + "SodiumClientMod"));
        assertEquals(IMPL + "gui/EmbeddiumOptions", Mc1201Tables.classOf(OLD + "gui/SodiumGameOptions"));
        assertEquals(IMPL + "gui/EmbeddiumOptions$QualitySettings", Mc1201Tables.classOf(OLD + "gui/SodiumGameOptions$QualitySettings"));
        assertEquals(IMPL + "gui/EmbeddiumGameOptionPages", Mc1201Tables.classOf(OLD + "gui/SodiumGameOptionPages"));
        assertEquals(IMPL + "gui/EmbeddiumVideoOptionsScreen", Mc1201Tables.classOf(OLD + "gui/SodiumOptionsGUI"));
        assertEquals(IMPL + "gui/options/storage/EmbeddiumOptionsStorage", Mc1201Tables.classOf(OLD + "gui/options/storage/SodiumOptionsStorage"));
        assertEquals(API + "options/structure/OptionStorage", Mc1201Tables.classOf(OLD + "gui/options/storage/OptionStorage"));
        assertEquals(API + "options/structure/OptionImpl$Builder", Mc1201Tables.classOf(OLD + "gui/options/OptionImpl$Builder"));
        assertEquals(API + "options/structure/OptionBinding", Mc1201Tables.classOf(OLD + "gui/options/binding/OptionBinding"));
        assertEquals(API + "options/control/ControlValueFormatter", Mc1201Tables.classOf(OLD + "gui/options/control/ControlValueFormatter"));
        assertEquals(IMPL + "gui/console/message/MessageLevel", Mc1201Tables.classOf(OLD + "gui/console/message/MessageLevel"));
        assertEquals(API + "options/structure/OptionPage", Mc1201Tables.forSource("1.19.2").classes.get(OLD + "gui/options/OptionPage"), "an older version's jar too");
    }

    @Test
    void theSettingsRowsAreOnlyThereBesideEmbeddium() {
        Mc1201Tables.setInstalled(Set.of("sodium"));
        assertEquals("net/caffeinemc/mods/sodium/client/SodiumClientMod", Mc1201Tables.classOf(OLD + "SodiumClientMod"));
        assertEquals(null, Mc1201Tables.classOf(OLD + "gui/options/OptionPage"));
    }

    @Test
    void anOlderVersionsStandInStays() {
        String renderer = OLD + "render/SodiumWorldRenderer", standIn = Mc1201Tables.forSource("1.19.2").classes.get(renderer);
        Mc1201Tables.setInstalled(Set.of("embeddium"));
        assertEquals(standIn, Mc1201Tables.forSource("1.19.2").classes.get(renderer));
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/SodiumWorldRenderer02", standIn);
    }

    @Test
    void noRowLeadsToSodiumBesideEmbeddium() {
        Mc1201Tables.setInstalled(Set.of("embeddium"));
        for (var row : Mc1201Tables.get().classes.entrySet()) {
            if (row.getKey().startsWith(OLD)) assertFalse(row.getValue().startsWith("net/caffeinemc/"), row.toString());
        }
    }

    @Test
    void withoutItNothingChangesAndTheTranslationsAreKeptApart() {
        String without = Mc1201Tables.fallbackRootsKey();
        assertEquals("[]", without);
        assertEquals("net/caffeinemc/mods/sodium/client/render/chunk/RenderSection", Mc1201Tables.classOf(OLD + "render/chunk/RenderSection"));
        Mc1201Tables.setInstalled(Set.of("sodium"));
        assertEquals("net/caffeinemc/mods/sodium/client/render/chunk/RenderSection", Mc1201Tables.classOf(OLD + "render/chunk/RenderSection"));
        assertEquals(without, Mc1201Tables.fallbackRootsKey());
        Mc1201Tables.setInstalled(Set.of("embeddium"));
        assertNotEquals(without, Mc1201Tables.fallbackRootsKey());
    }

    /** The calls of the method after the migration, as {@code owner.name desc}. */
    private static java.util.List<String> migrated(String argument, AbstractInsnNode... body) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "test/Options";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "use", "(L" + argument + ";)V", null, null);
        for (AbstractInsnNode in : body) m.instructions.add(in);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 3;
        m.maxLocals = 1;
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        java.util.List<String> calls = new java.util.ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name + c.desc);
        return calls;
    }

    /** The old screen made its pages itself; Embeddium's takes them. */
    @Test
    void theSettingsScreenGetsItsPages() {
        String screen = IMPL + "gui/EmbeddiumVideoOptionsScreen", parent = "net/minecraft/client/gui/screens/Screen";
        assertEquals(java.util.List.of(
                "org/kylebeep/legacyconnector/v1_20_1/migrate/EmbeddiumCompat.pages(L" + parent + ";)Ljava/util/List;",
                screen + ".<init>(L" + parent + ";Ljava/util/List;)V"),
                migrated(parent, new TypeInsnNode(Opcodes.NEW, screen), new InsnNode(Opcodes.DUP), new VarInsnNode(Opcodes.ALOAD, 0),
                        new MethodInsnNode(Opcodes.INVOKESPECIAL, screen, "<init>", "(L" + parent + ";)V", false), new InsnNode(Opcodes.POP)));
    }

    /** {@code writeChanges()} was {@code writeToDisk(this)}, which is all that is left. */
    @Test
    void theOptionsAreWrittenByTheStaticMethod() {
        String options = IMPL + "gui/EmbeddiumOptions";
        assertEquals(java.util.List.of(options + ".writeToDisk(L" + options + ";)V"),
                migrated(options, new VarInsnNode(Opcodes.ALOAD, 0), new MethodInsnNode(Opcodes.INVOKEVIRTUAL, options, "writeChanges", "()V", false)));
    }

    /** An option or a group without an id was allowed; Embeddium 1.0 throws when it is built. */
    @Test
    void buildersStartWithTheIdTheyFellBackTo() {
        String made = "org/embeddedt/embeddium/api/options/structure/", storage = made + "OptionStorage";
        String helper = "org/kylebeep/legacyconnector/v1_20_1/migrate/EmbeddiumCompat.";
        assertEquals(java.util.List.of(helper + "optionBuilder(Ljava/lang/Class;Ljava/lang/Object;)Ljava/lang/Object;"),
                migrated(storage, new InsnNode(Opcodes.ACONST_NULL), new VarInsnNode(Opcodes.ALOAD, 0), new MethodInsnNode(Opcodes.INVOKESTATIC, made + "OptionImpl",
                        "createBuilder", "(Ljava/lang/Class;L" + storage + ";)L" + made + "OptionImpl$Builder;", false), new InsnNode(Opcodes.POP)));
        assertEquals(java.util.List.of(helper + "groupBuilder()Ljava/lang/Object;"),
                migrated(storage, new MethodInsnNode(Opcodes.INVOKESTATIC, made + "OptionGroup", "createBuilder", "()L" + made + "OptionGroup$Builder;", false),
                        new InsnNode(Opcodes.POP)));
    }
}
