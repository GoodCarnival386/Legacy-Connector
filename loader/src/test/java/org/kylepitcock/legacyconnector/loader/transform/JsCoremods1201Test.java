package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void hookDescriptorsTakeTheMigratedMinecraftClassesButTargetsKeepVanillaOnes() {
        var mc = java.util.Map.of("net/minecraft/world/item/enchantment/Enchantment", "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyEnchantment");
        String script = "var t = {'type': 'METHOD', 'class': 'net.minecraft.world.item.enchantment.Enchantment', 'methodName': 'x',"
                + " 'methodDesc': '(Lnet/minecraft/world/item/enchantment/Enchantment;)I'};"
                + " new MethodInsnNode(184, 'mod/Hooks', 'getMaxLevel', '(Lnet/minecraft/world/item/enchantment/Enchantment;)I', false);";
        String out = JsCoremods1201.convert(script, n -> n, java.util.Map.of(), mc);
        assertTrue(out.contains("'methodDesc': '(Lnet/minecraft/world/item/enchantment/Enchantment;)I'"), out);
        assertTrue(out.contains("'getMaxLevel', '(Lorg/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyEnchantment;)I'"), out);
        assertTrue(out.contains("'class': 'net.minecraft.world.item.enchantment.Enchantment'"), out);
    }
}
