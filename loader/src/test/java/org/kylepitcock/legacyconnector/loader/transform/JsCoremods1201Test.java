package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Map;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class JsCoremods1201Test {
    private static String convert(String script) {
        return JsCoremods1201.convert(script, UnaryOperator.identity(), Map.of("m_63993_", "generator"));
    }

    @Test
    void plainMapCallBecomesIdentity() {
        assertEquals("var n = (function (n) { return n; })('generator');", convert("var n = ASMAPI.mapMethod('m_63993_');"));
    }

    @Test
    void qualifiedMapCallKeepsNoDanglingQualifier() {
        // TypeScript output: the module object in front of ASMAPI
        String out = convert("if (m.name == coremods_1.ASMAPI.mapMethod('m_63993_') && m.desc == x) {}");
        assertEquals("if (m.name == (function (n) { return n; })('generator') && m.desc == x) {}", out);
        assertFalse(out.contains("coremods_1."));
    }

    @Test
    void otherCallsAreKept() {
        assertEquals("coremods_1.ASMAPI.log('INFO', 'x');", convert("coremods_1.ASMAPI.log('INFO', 'x');"));
        assertEquals("(function (n) { return n; })('generator')", convert("ASMAPI.mapField('m_63993_')"));
    }
}
