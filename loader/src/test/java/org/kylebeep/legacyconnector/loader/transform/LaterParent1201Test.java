package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A mod's class that is translated before its own parent, which a pass has yet to put on a class of the layer, gets no default over that class's methods. */
class LaterParent1201Test implements Opcodes {
    private static final String GENERATOR = "net/minecraft/world/level/chunk/ChunkGenerator";

    private static ClassNode cls(String name, String sup, int access) {
        ClassNode c = new ClassNode();
        c.version = V1_8;
        c.access = ACC_PUBLIC | access;
        c.name = name;
        c.superName = sup;
        return c;
    }

    private static List<String> names(ClassNode c) {
        return c.methods.stream().map(m -> m.name).filter(n -> !n.equals("<init>")).sorted().toList();
    }

    /** The child is migrated first, as "mod/Own" is before "mod/Still". */
    private static ClassNode migratedFirst(ClassNode child, ClassNode parent, String source) {
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(child).add(parent);
        String later = Forge1201Transformer.laterParent(parent, source);
        if (later != null) h.willExtend(parent.name, later);
        Mc1201Migration.apply(child, h, Mc1201Tables.forSource(source));
        return child;
    }

    @Test
    void aParticleBelowAnotherOfItsModKeepsDrawingItself() {
        ClassNode still = cls("mod/Still", Particle1132Pass.PARTICLE, ACC_ABSTRACT);
        assertEquals(List.of(), names(migratedFirst(cls("mod/Own", "mod/Still", 0), still, "1.13.2")), "the layer's class draws and names the sheet");
    }

    @Test
    void anotherJarsParticleClassCountsToo() {
        ClassInfo still = new ClassInfo("lib/Still", Particle1132Pass.STAND_IN, List.of(), ACC_PUBLIC | ACC_ABSTRACT);
        ClassNode own = cls("mod/Own", "lib/Still", 0);
        Mc1201Migration.apply(own, new Mc1201Hierarchy().peers(Map.of("lib/Still", still)).add(own), Mc1201Tables.forSource("1.13.2"));
        assertEquals(List.of(), names(own));
    }

    /** 1.15's chunk generator constructor: the parent goes on the layer's generator, which has the sea level and the heights. */
    @Test
    void aGeneratorBelowAnotherOfItsMod() {
        SuperStandIn1165Pass.Rebase r = SuperStandIn1165Pass.REBASES.get(GENERATOR);
        ClassNode base = cls("mod/Terrain", GENERATOR, ACC_ABSTRACT);
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", r.ctorDesc(), null, null);
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, GENERATOR, "<init>", r.ctorDesc(), false));
        base.methods.add(init);
        assertEquals(r.to(), Forge1201Transformer.laterParent(base, "1.15.2"));
        ClassNode child = migratedFirst(cls("mod/Caves", "mod/Terrain", 0), base, "1.15.2");
        assertEquals(List.of(), names(child).stream().filter(List.of("getSeaLevel", "getMinY", "getGenDepth")::contains).toList());
    }

    @Test
    void onlyInTheVersionsThePassesServe() {
        assertEquals(Carver1165Pass.STAND_IN, Forge1201Transformer.laterParent(cls("mod/Cave", Carver1165Pass.CARVER, 0), "1.16.5"));
        assertNull(Forge1201Transformer.laterParent(cls("mod/Cave", Carver1165Pass.CARVER, 0), "1.18.2"));
        assertNull(Forge1201Transformer.laterParent(cls("mod/Smoke", Particle1132Pass.PARTICLE, 0), "1.14.4"));
        assertNull(Forge1201Transformer.laterParent(cls("mod/Smoke", "net/minecraft/client/particle/TerrainParticle", 0), "1.13.2"));
    }
}
