package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * The start and end of 1.7.10's server thread and the start of its worlds' tick (a library mod keeps the server and its thread from the first, forgets them at
 * the last and runs the tasks other threads left for the server at the third). The keys are the loader's: the start of a method is {@code head-cancel}, its
 * only return {@code tail}.
 */
class CoremodServerRunTest {
    private static final String SERVER = "net/minecraft/server/MinecraftServer.";

    @Test
    void thePlacesAreKeyedByTheOldMethods() throws Exception {
        String source = read("v1_7_10/bridge/CoremodSitesServer.java").replaceAll("\\s+", " ");
        assertTrue(source.contains("SERVER_RUN = CoremodSites.site(\"server thread start\", SERVER, \"" + SERVER + "run()V#head-cancel\""));
        assertTrue(source.contains("SERVER_RUN_END = CoremodSites.site(\"server thread end\", SERVER, \"" + SERVER + "run()V#tail\""));
        assertTrue(source.contains("SERVER_LEVELS = CoremodSites.site(\"server tick of worlds and connections\", SERVER, \"" + SERVER + "func_71190_q()V#head-cancel\""));
    }

    /** 1.21.1's runServer has one return, as 1.7.10's run had; tickChildren is what tickServer calls where tick called updateTimeLightAndEntities. */
    @Test
    void theModernMethodsHaveOneStartAndOneReturn() throws Exception {
        var node = new org.objectweb.asm.tree.ClassNode();
        try (var in = net.minecraft.server.MinecraftServer.class.getResourceAsStream("MinecraftServer.class")) {
            new org.objectweb.asm.ClassReader(in).accept(node, 0);
        }
        int[] returns = {0, 0};
        for (var m : node.methods) for (var i : m.instructions) {
            if (i.getOpcode() != org.objectweb.asm.Opcodes.RETURN) continue;
            if (m.name.equals("runServer")) returns[0]++;
            if (m.name.equals("tickChildren")) returns[1]++;
        }
        assertEquals("1 1", returns[0] + " " + returns[1]);
        var at = Pattern.compile("method = \"(\\w+)\", at = @At\\(\"(\\w+)\"\\)").matcher(read("mixin/ServerRunHookMixin.java"));
        StringBuilder places = new StringBuilder();
        while (at.find()) places.append(at.group(1)).append(' ').append(at.group(2)).append(';');
        assertEquals("runServer HEAD;runServer RETURN;tickChildren HEAD;", places.toString());
        assertTrue(Files.readString(Path.of("src/main/resources/legacyconnector.mixins.json")).contains("\"ServerRunHookMixin\""));
    }

    /** Without a hook nothing is asked, no view of the server is made. */
    @Test
    void nothingHappensWithoutAHook() {
        assertEquals(false, CoremodSitesServer.runStarts(null));
        assertEquals(false, CoremodSitesServer.levelsTick(null));
        CoremodSitesServer.runEnds();
    }

    private static String read(String file) throws Exception {
        return Files.readString(Path.of("src/main/java/org/kylebeep/legacyconnector", file));
    }
}
