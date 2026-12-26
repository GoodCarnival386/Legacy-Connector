package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;

/**
 * The call rows of forward stage Y0 that name {@code Members1132}, {@code ClientMembers1132} or {@code Saved1132} name a public static method of the descriptor the loader
 * calls: the row's own, or the call's with the receiver first (without it for a static call).
 */
class Rows1132Test {
    @Test
    void everyMemberHelperExists() throws Exception {
        int checked = 0;
        for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.13.2/mc-calls.tsv"))) {
            if (l.isBlank() || l.startsWith("#")) continue;
            String[] f = l.split("\t", -1);
            if (!f[3].endsWith("/Members1132") && !f[3].endsWith("/ClientMembers1132") && !f[3].endsWith("/Saved1132")) continue;
            String desc = f[2].replace("@special", "");
            String[] wanted = f.length > 5 && !f[5].equals("-") ? new String[] {f[5]}
                    : new String[] {desc, "(L" + f[0] + ";" + desc.substring(1)};
            Class<?> helper = Class.forName(f[3].replace('/', '.'), false, getClass().getClassLoader());
            assertTrue(Arrays.stream(helper.getDeclaredMethods()).anyMatch(m -> matches(m, f[4], wanted)), "no helper for " + l);
            checked++;
        }
        assertTrue(checked > 20, "rows checked: " + checked);
    }

    private static boolean matches(Method m, String name, String[] wanted) {
        return m.getName().equals(name) && Modifier.isStatic(m.getModifiers()) && Modifier.isPublic(m.getModifiers())
                && Arrays.asList(wanted).contains(Type.getMethodDescriptor(m));
    }
}
