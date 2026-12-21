package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;

/**
 * Every 1.19.2 row naming {@link ProbeGaps1192} or {@link ProbeClientGaps1192} (the offline probe's members) names a public static helper whose
 * descriptor is the call's: the receiver first for an instance call ({@code $get$}/{@code $set$} rows are field reads and writes), then the arguments,
 * and the same result.
 */
class ProbeGaps1192RowsTest {
    private static final List<String> STATIC_CALLS = List.of("particle", "forMetadata", "downloadTo", "setupNetherLevel");

    @Test
    void everyRowHasItsHelper() throws Exception {
        int checked = 0;
        for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.19.2/mc-calls.tsv"))) {
            String[] f = l.split("\t", -1);
            if (f.length < 5 || l.startsWith("#") || !f[3].endsWith("/ProbeGaps1192") && !f[3].endsWith("/ProbeClientGaps1192")) continue;
            Class<?> helper = f[3].endsWith("/ProbeClientGaps1192") ? ProbeClientGaps1192.class : ProbeGaps1192.class;
            Type call = Type.getMethodType(f[2]);
            List<String> want = new ArrayList<>();
            if (!STATIC_CALLS.contains(f[1])) want.add(Type.getObjectType(f[0]).getDescriptor());
            for (Type t : call.getArgumentTypes()) want.add(t.getDescriptor());
            Method m = Arrays.stream(helper.getMethods()).filter(x -> x.getName().equals(f[4])).findFirst().orElse(null);
            assertTrue(m != null && Modifier.isStatic(m.getModifiers()), "no public static " + f[4] + ": " + l);
            Type got = Type.getType(m);
            List<String> gotArgs = Arrays.stream(got.getArgumentTypes()).map(Type::getDescriptor).toList();
            assertEquals(want, gotArgs, l);
            assertEquals(call.getReturnType().getDescriptor(), got.getReturnType().getDescriptor(), l);
            checked++;
        }
        assertTrue(checked == 16, "rows checked: " + checked);
    }
}
