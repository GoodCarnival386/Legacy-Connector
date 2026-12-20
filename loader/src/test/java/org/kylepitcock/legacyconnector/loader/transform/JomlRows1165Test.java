package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

/** The 1.19.2 stage's JOML call rows reach 1.16.5 and 1.18.2 jars (the jar is renamed to org/joml names first). */
class JomlRows1165Test {
    @Test
    void jomlRowsAreInEveryChain() {
        for (String source : new String[] {"1.16.5", "1.17.1", "1.18.2", "1.19.2"}) {
            Mc1201Tables t = Mc1201Tables.forSource(source);
            assertNotNull(t.calls.get("org/joml/Vector3f.rotationDegrees(F)Lorg/joml/Quaternionf;"), source);
            assertNotNull(t.calls.get("org/joml/Vector3f.setX(F)V"), source);
        }
    }
}
