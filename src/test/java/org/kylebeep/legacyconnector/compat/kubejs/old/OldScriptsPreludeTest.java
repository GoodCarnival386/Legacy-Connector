package org.kylebeep.legacyconnector.compat.kubejs.old;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.Function;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** old-scripts.js without the game: Rhino reads it, and everything it asks of the Java side is there. */
class OldScriptsPreludeTest {
    private static String prelude() throws Exception {
        try (InputStream in = OldScriptsPreludeTest.class.getResourceAsStream("/legacyconnector/kubejs/old-scripts.js")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void rhinoReadsIt() throws Exception {
        Context cx = new ContextFactory().enter();
        Object f = cx.evaluateString(cx.initStandardObjects(), prelude(), "old-scripts.js", 1, null);
        assertInstanceOf(Function.class, f);
    }

    @Test
    void theHostHasEveryMethodItCalls() throws Exception {
        String host = Files.readString(Path.of("src/main/java/org/kylebeep/legacyconnector/compat/kubejs/old/OldHost.java"));
        Set<String> missing = new TreeSet<>();
        var m = Pattern.compile("\\bLC\\.(\\w+)\\(").matcher(prelude());
        int calls = 0;
        while (m.find()) {
            calls++;
            if (!Pattern.compile("\\n    public [^=;]*\\b" + m.group(1) + "\\(").matcher(host).find()) missing.add(m.group(1));
        }
        assertTrue(calls > 50);
        assertEquals(Set.of(), missing);
    }

    /** Rhino matches a Java method by the number of arguments: one left out is no null, it is "Can't find method". */
    @Test
    void theCallsPassAsManyArgumentsAsTheHostTakes() throws Exception {
        String host = Files.readString(Path.of("src/main/java/org/kylebeep/legacyconnector/compat/kubejs/old/OldHost.java"));
        String js = prelude();
        Set<String> wrong = new TreeSet<>();
        var m = Pattern.compile("\\bLC\\.(\\w+)\\(").matcher(js);
        while (m.find()) {
            int given = arguments(js, m.end() - 1);
            var sig = Pattern.compile("\\n    public [^=;(]*\\b" + m.group(1) + "\\(([^)]*)\\)").matcher(host);
            boolean fits = false;
            while (sig.find()) {
                String params = sig.group(1).replaceAll("<[^>]*>", "").replaceFirst("^Context \\w+(?:, )?", "").trim();
                int takes = params.isEmpty() ? 0 : params.split(",").length;
                fits |= takes == given || params.contains("...") && given >= takes - 1;
            }
            if (!fits) wrong.add(m.group(1) + " with " + given + " in line " + js.substring(0, m.start()).lines().count());
        }
        assertEquals(Set.of(), wrong);
    }

    private static int arguments(String js, int open) {
        int depth = 0;
        int commas = 0;
        boolean any = false;
        char quote = 0;
        for (int i = open; i < js.length(); i++) {
            char c = js.charAt(i);
            if (quote != 0) {
                if (c == '\\') i++;
                else if (c == quote) quote = 0;
                continue;
            }
            if (c == '(' || c == '[' || c == '{') {
                any |= depth++ > 0;
            } else if (c == ')' || c == ']' || c == '}') {
                if (--depth == 0) return any ? commas + 1 : 0;
            } else if (c == ',' && depth == 1) {
                commas++;
            } else if (!Character.isWhitespace(c)) {
                any = true;
                if (c == '\'' || c == '"' || c == '`') quote = c;
            }
        }
        throw new IllegalArgumentException("unclosed call");
    }
}
