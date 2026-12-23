package org.kylepitcock.legacyconnector.fabric.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Every helper a row of the Fabric 1.20.1 call table names exists with exactly the descriptor the loader writes into the mod: a helper that takes a parent
 * type needs its descriptor in the row, otherwise the call ends in a NoSuchMethodError in the game.
 */
class FabricCallRowsTest {
    private static final Path TABLE = Path.of("loader/src/main/resources/legacyconnector/forward/fabric-1.20.1/mc-calls.tsv");
    private static final String HELPERS = "org/kylepitcock/legacyconnector/fabric/v1_20_1/";

    @Test
    void helpersHaveTheDescriptorOfTheirRow() throws Exception {
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (String line : Files.readAllLines(TABLE)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t");
            if (f[3].startsWith("=")) continue;
            Set<String> accepted = new HashSet<>();
            if (f.length > 5 && !f[5].equals("-")) accepted.add(f[5]);
            else if (f[1].equals("<init>")) accepted.add(f[2].substring(0, f[2].length() - 1) + "L" + f[0] + ";");
            else { // a static method keeps its descriptor, an instance method gets its owner in front
                accepted.add(f[2]);
                accepted.add("(L" + f[0] + ";" + f[2].substring(1));
            }
            Class<?> helper = Class.forName((f[3].contains("/") ? f[3] : HELPERS + f[3]).replace('/', '.'), false, getClass().getClassLoader());
            boolean found = false;
            for (Method m : helper.getDeclaredMethods()) {
                found |= Modifier.isStatic(m.getModifiers()) && m.getName().equals(f[4])
                    && accepted.contains(MethodType.methodType(m.getReturnType(), m.getParameterTypes()).toMethodDescriptorString());
            }
            if (!found) wrong.add(f[0] + "." + f[1] + f[2] + " -> " + f[3] + "." + f[4]);
            checked++;
        }
        assertEquals(List.of(), wrong);
        assertTrue(checked > 50, "rows read: " + checked);
    }
}
