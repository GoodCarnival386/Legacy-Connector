package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The coremods' parent loader is asked for a class file only where it can have one; every answer stays what the parent would have said. */
class HostClassFilesTest {
    private final List<String> asked = new ArrayList<>(), askedJdk = new ArrayList<>();

    private ClassLoader answering(List<String> log, Set<String> has) {
        return new ClassLoader(null) {
            @Override
            public URL getResource(String name) {
                log.add(name);
                try {
                    return has.contains(name) ? java.net.URI.create("file:/" + name).toURL() : null;
                } catch (java.net.MalformedURLException e) {
                    throw new IllegalStateException(e);
                }
            }
        };
    }

    private final ClassLoader loader = HostClassFiles.of(answering(asked, Set.of("game/pkg/A.class", "assets/x.png", "Default.class", "META-INF/versions/9/q/B.class")),
            Set.of("game.pkg"), answering(askedJdk, Set.of("only/jdk/C.class")));

    @Test
    void aModsClassIsNotLookedForInTheModules() {
        assertNull(loader.getResource("some/mod/Tile.class"));
        assertEquals(List.of(), asked);
        assertEquals(List.of("some/mod/Tile.class"), askedJdk);
    }

    @Test
    void whatTheHostCanHaveIsAskedAsBefore() {
        for (String n : List.of("game/pkg/A.class", "assets/x.png", "Default.class", "META-INF/versions/9/q/B.class")) assertNotNull(loader.getResource(n), n);
        assertNull(loader.getResource("game/pkg/Missing.class"));
        assertNull(loader.getResource("some/mod/lang.txt"));
        assertEquals(6, asked.size());
        assertNotNull(loader.getResource("only/jdk/C.class"));
    }

    /** The launcher's class path can hold the unpatched game: its files were never the game loader's answer. */
    @Test
    void aFileOnlyOnTheClassPathStaysUnseen() {
        String own = getClass().getName().replace('.', '/') + ".class";
        assertNotNull(ClassLoader.getSystemClassLoader().getResource(own));
        assertNull(HostClassFiles.of(answering(asked, Set.of()), ModuleLayer.empty()).getResource(own));
        assertEquals(List.of(), asked);
    }

    @Test
    void theLayersBelowAndTheJdkCount() {
        Set<String> boot = HostClassFiles.packages(ModuleLayer.boot());
        assertTrue(boot.contains("java.lang") && boot.contains("jdk.internal.misc"), "exported and hidden packages");
        ClassLoader own = getClass().getClassLoader();
        assertSame(own, HostClassFiles.of(own, null));
    }
}
