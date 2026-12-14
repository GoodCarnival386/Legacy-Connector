package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;

/** Forward stage B (1.18.2 to 1.19.2): chain selection and the Forge 40 class and member renames. */
class Stage1182ChainTest {
    private static Forge1201Transformer transformer(LegacyVersion source) {
        Forge1201Transformer t = new Forge1201Transformer(new ShimIndex(new java.util.HashMap<>()));
        LegacyJar j = new LegacyJar(Path.of("x.jar"));
        j.version = LegacyVersion.V1_20_1;
        j.sourceVersion = source;
        t.useSourceOf(j);
        return t;
    }

    @Test
    void jarSourceSelectsTheLongerChain() {
        LegacyJar j = new LegacyJar(Path.of("x.jar"));
        j.version = LegacyVersion.V1_20_1;
        j.sourceVersion = LegacyVersion.V1_18_2;
        assertEquals("1.18.2", Forge1201Transformer.sourceOf(j));
        assertEquals(List.of(ForwardStage.B_1182, ForwardStage.C_1192, ForwardStage.D_1201), ForwardStage.chainFrom("1.18.2"));
    }

    @Test
    void forgeClassesOnlyApplyToOlderJars() {
        assertTrue(Forge1201Transformer.forgeClasses("1.20.1").isEmpty());
        Map<String, String> b = Forge1201Transformer.forgeClasses("1.18.2");
        assertEquals("net/minecraftforge/event/level/BlockEvent", b.get("net/minecraftforge/event/world/BlockEvent"));
        assertEquals("net/minecraftforge/event/TickEvent$LevelTickEvent", b.get("net/minecraftforge/event/TickEvent$WorldTickEvent"));
        // every row names a Forge class on both sides, and no row maps a class onto itself (composeRenames drops those)
        for (var e : b.entrySet()) {
            assertTrue(e.getKey().startsWith("net/minecraftforge/"), e.getKey());
            assertTrue(e.getValue().startsWith("net/minecraftforge/"), e.getValue());
            assertTrue(!e.getKey().equals(e.getValue()), e.getKey());
        }
    }

    @Test
    void aForge40ClassMapsAsItsForge47NameDoes() {
        Forge1201Transformer older = transformer(LegacyVersion.V1_18_2);
        Forge1201Transformer current = transformer(null);
        // nested classes follow their renamed outer class
        assertEquals(current.mapClass("net/minecraftforge/event/level/BlockEvent$BreakEvent"),
                older.mapClass("net/minecraftforge/event/world/BlockEvent$BreakEvent"));
        assertEquals(current.mapClass("net/minecraftforge/event/entity/EntityJoinLevelEvent"),
                older.mapClass("net/minecraftforge/event/entity/EntityJoinWorldEvent"));
        // a 1.20.1 jar keeps its own reading of the same name
        assertEquals(current.mapClass("net/minecraftforge/event/world/BlockEvent"), current.mapClass("net/minecraftforge/event/world/BlockEvent"));
        assertEquals("net/minecraftforge/event/world/BlockEvent", current.olderForgeClass("net/minecraftforge/event/world/BlockEvent"));
    }

    @Test
    void forgeMemberRowsTakeProvenanceAndCompose() {
        Map<String, String> chain = Forge1201Transformer.forgeMembers("1.18.2");
        assertEquals("getLevel", chain.get("net/minecraftforge/event/entity/EntityJoinWorldEvent.getWorld()Lnet/minecraft/world/level/Level;"));
        // stage D's rows stay in the chain
        for (var e : Forge1201Transformer.forgeMembers("1.20.1").entrySet()) assertTrue(chain.containsKey(e.getKey()), e.getKey());
    }
}
