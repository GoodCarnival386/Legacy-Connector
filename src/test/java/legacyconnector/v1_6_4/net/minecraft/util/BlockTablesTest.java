package legacyconnector.v1_6_4.net.minecraft.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.synth.SynthDemand;
import org.kylebeep.legacyconnector.loader.transform.Hierarchy;
import org.kylebeep.legacyconnector.loader.transform.LinkReport;
import org.kylebeep.legacyconnector.loader.transform.ShimLinker;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code Block.lightOpacity[id]} and its sisters as a 1.6.4 mod uses them: a mod class with the array instructions goes through the linker and runs against the
 * real facade. The block with the id must have the value a mod wrote, and the arrays must show what the blocks have.
 */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class BlockTablesTest implements Opcodes {
    private static final IdRegistry.Resolver NO_OBJECTS = new IdRegistry.Resolver() {
        public Object block(String n) { return null; }
        public Object item(String n) { return null; }
        public Object biome(String f) { return null; }
        public Object potion(String f) { return null; }
        public Object enchantment(String f) { return null; }
    };
    private static final String BLOCK = "legacyconnector/v1_7_10/net/minecraft/block/Block";
    private static final String[] INTS = {"lightOpacity", "lightValue"}, FLAGS = {"opaqueCubeLookup", "canBlockGrass", "useNeighborBrightness"};
    private static Class<?> mod;

    /** A block that is a full cube of stone. */
    public static class Cube extends Block {
        public Cube(int id) {
            super(Material.rock);
            Ids.claimBlock(this, id);
        }

        boolean fullBlock() {
            return isFullBlock();
        }
    }

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        mod = translatedMod();
    }

    @AfterAll
    static void leaveNoTables() {
        Ids.forgetForTest();
    }

    @BeforeEach
    void freshTables() {
        Ids.useForTest(IdRegistry.vanilla(NO_OBJECTS).logTo(s -> {}), new Block[IdRegistry.Kind.BLOCK.size], new Item[IdRegistry.Kind.ITEM.size]);
        for (String f : INTS) java.util.Arrays.fill((int[]) read(f), 0); // one array for the whole game before
        for (String f : FLAGS) java.util.Arrays.fill((boolean[]) read(f), false);
        Ids.useForTest(IdRegistry.vanilla(NO_OBJECTS).logTo(s -> {}), new Block[IdRegistry.Kind.BLOCK.size], new Item[IdRegistry.Kind.ITEM.size]);
    }

    /** {@code class Mod { static int[] read_f() { return Block.f; } static void write_f(int id, int v) { Block.f[id] = v; } ... }} and a block that writes in its constructor. */
    private static Class<?> translatedMod() throws Exception {
        Map<String, ClassInfo> shim = new HashMap<>();
        for (Class<?> c : new Class<?>[] {Object.class, Block.class, legacyconnector.v1_6_4.facade.net.minecraft.block.Block.class}) {
            ClassNode n = new ClassNode();
            try (var in = c.getResourceAsStream("/" + c.getName().replace('.', '/') + ".class")) {
                new ClassReader(in.readAllBytes()).accept(n, ClassReader.SKIP_CODE);
            }
            shim.put(n.name, ClassInfo.of(n));
        }
        Hierarchy h = new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_6_4);
        String self = "legacyconnector/v1_6_4/net/minecraft/util/BlockTablesTest$Mod", cube = "legacyconnector/v1_6_4/net/minecraft/util/BlockTablesTest$Cube";
        ClassNode base = new ClassNode();
        try (var in = Cube.class.getResourceAsStream("/" + cube + ".class")) {
            new ClassReader(in.readAllBytes()).accept(base, ClassReader.SKIP_CODE);
        }
        h.addLocal(ClassInfo.of(base));
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = self;
        n.superName = cube;
        MethodNode ctor = new MethodNode(ACC_PUBLIC, "<init>", "(I)V", null, null);
        n.methods.add(ctor);
        ctor.visitVarInsn(ALOAD, 0);
        ctor.visitVarInsn(ILOAD, 1);
        ctor.visitMethodInsn(INVOKESPECIAL, cube, "<init>", "(I)V", false);
        for (String f : INTS) store(ctor, f, "[I", 1, () -> ctor.visitIntInsn(BIPUSH, 7));
        for (String f : FLAGS) store(ctor, f, "[Z", 1, () -> ctor.visitInsn(ICONST_1));
        ctor.visitInsn(RETURN);
        for (String[] set : new String[][] {INTS, FLAGS}) {
            String desc = set == INTS ? "[I" : "[Z";
            for (String f : set) {
                MethodNode get = new MethodNode(ACC_PUBLIC | ACC_STATIC, "read_" + f, "()Ljava/lang/Object;", null, null);
                get.visitFieldInsn(GETSTATIC, BLOCK, f, desc);
                get.visitInsn(ARETURN);
                MethodNode put = new MethodNode(ACC_PUBLIC | ACC_STATIC, "write_" + f, "(II)V", null, null);
                store(put, f, desc, 0, () -> put.visitVarInsn(ILOAD, 1));
                put.visitInsn(RETURN);
                n.methods.add(get);
                n.methods.add(put);
            }
        }
        h.addLocal(ClassInfo.of(n));
        ShimLinker.apply(n, h, new LinkReport(), new SynthDemand());
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        n.accept(w);
        return java.lang.invoke.MethodHandles.lookup().defineClass(w.toByteArray());
    }

    private static void store(MethodNode m, String field, String desc, int local, Runnable value) {
        m.visitFieldInsn(GETSTATIC, BLOCK, field, desc);
        m.visitVarInsn(ILOAD, local);
        value.run();
        m.visitInsn(desc.equals("[I") ? IASTORE : BASTORE);
    }

    private static Object read(String field) {
        try {
            return mod.getMethod("read_" + field).invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void write(String field, int id, int value) throws Exception {
        mod.getMethod("write_" + field, int.class, int.class).invoke(null, id, value);
    }

    private static int number(String field, int id) {
        return ((int[]) read(field))[id];
    }

    private static boolean flag(String field, int id) {
        return ((boolean[]) read(field))[id];
    }

    @Test
    void aStoreReachesTheBlock() throws Exception {
        Cube block = new Cube(900);
        assertEquals(255, block.getLightOpacity());
        write("lightOpacity", 900, 0);
        write("lightValue", 900, 9);
        write("opaqueCubeLookup", 900, 0);
        write("canBlockGrass", 900, 1);
        write("useNeighborBrightness", 900, 1);
        assertEquals(0, block.getLightOpacity());
        assertEquals(9, block.getLightValue());
        assertFalse(block.fullBlock());
        assertTrue(block.getCanBlockGrass());
        assertTrue(block.getUseNeighborBrightness());
        assertEquals(9, number("lightValue", 900));
        assertTrue(flag("useNeighborBrightness", 900));
    }

    @Test
    void theArraysShowWhatTheBlocksHave() {
        Cube before = new Cube(901);
        before.setLightOpacity(3);
        assertEquals(3, number("lightOpacity", 901));
        assertTrue(flag("opaqueCubeLookup", 901));
        Cube after = new Cube(902); // the arrays exist by now
        assertEquals(255, number("lightOpacity", 902));
        after.setLightOpacity(2).setLightLevel(1.0F);
        assertEquals(2, number("lightOpacity", 902));
        assertEquals(15, number("lightValue", 902));
        assertEquals(0, number("lightOpacity", 903));
        assertTrue(flag("canBlockGrass", 0)); // Block's static initialiser
        assertSame(read("lightOpacity"), read("lightOpacity"));
    }

    @Test
    void whatIsWrittenBeforeTheBlockIsMadeStaysWhereTheConstructorLeftItAlone() throws Exception {
        for (String f : INTS) write(f, 904, 6);
        for (String f : FLAGS) write(f, 904, 1);
        Cube block = new Cube(904);
        assertEquals(6, block.getLightValue());
        assertTrue(block.getUseNeighborBrightness());
        assertEquals(255, block.getLightOpacity());
        assertFalse(block.getCanBlockGrass());
        assertEquals(255, number("lightOpacity", 904));
        assertEquals(6, number("lightValue", 904));
    }

    @Test
    void aConstructorWritesForItsOwnBlockWhenTheIdWasTaken() throws Exception {
        Cube holder = new Cube(905);
        Block second = (Block) mod.getConstructor(int.class).newInstance(905);
        int id = Ids.claimedBlockId(second);
        assertFalse(id == 905);
        assertEquals(255, holder.getLightOpacity());
        assertEquals(0, holder.getLightValue());
        assertFalse(holder.getUseNeighborBrightness());
        assertEquals(7, second.getLightOpacity());
        assertEquals(7, second.getLightValue());
        assertTrue(second.getUseNeighborBrightness());
        assertEquals(7, number("lightOpacity", id));
        assertEquals(255, number("lightOpacity", 905));
    }

    @Test
    void aRegisteredBlockGivesTheLightWrittenLater() throws Exception {
        Cube block = new Cube(906);
        LegacyBlockAdapter host = LegacyBlockAdapter.create(block);
        block.mcc$modern = host.block();
        write("lightValue", 906, 12);
        org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockCore.refreshAll(); // after preInit and postInit
        assertEquals(12, host.block().defaultBlockState().getLightEmission());
    }

    @Test
    void aNumberSetWhileDrawingIsTheDrawingThreadsOwn() throws Exception {
        Cube block = new Cube(907);
        write("lightValue", 907, 4);
        BlockTables.forAll = () -> false;
        write("lightValue", 907, 13);
        assertEquals(13, block.getLightValue());
        int[] other = new int[2];
        Thread t = new Thread(() -> {
            other[0] = block.getLightValue();
            other[1] = number("lightValue", 907);
        });
        t.start();
        t.join();
        assertEquals(4, other[0]);
        assertEquals(4, other[1]);
        write("lightValue", 907, 4);
        assertEquals(4, block.getLightValue());
    }

    @Test
    void aStoreOutsideTheArrayThrowsAsTheInstructionDid() {
        var e = assertThrows(InvocationTargetException.class, () -> write("lightOpacity", 5000, 1));
        assertTrue(e.getCause() instanceof ArrayIndexOutOfBoundsException);
    }
}
