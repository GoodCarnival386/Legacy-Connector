package org.kylepitcock.legacyconnector.loader.transform;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Forge 1.20.1 JavaScript coremods ({@code META-INF/coremods.json} and the scripts it lists) on NeoForge 1.21.1's coremod engine. The engine
 * and the script format are the same; the names are not:
 *
 * <ul>
 *   <li>{@code net.minecraftforge.coremod.api.ASMAPI} is {@code net.neoforged.coremod.api.ASMAPI} (the script's first line failed with
 *       ClassNotFoundException before anything else ran);</li>
 *   <li>other Forge classes the script names (target classes, descriptors, {@code Java.type}) follow the bytecode's class renames, dotted
 *       or slashed;</li>
 *   <li>SRG member names ({@code m_46859_}, {@code f_46441_}) are Mojang names, the names the 1.21.1 runtime uses;</li>
 *   <li>{@code mapMethod}/{@code mapField} (SRG to runtime names) are gone with SRG: the name, now Mojang already, is used as is.</li>
 * </ul>
 */
final class JsCoremods1201 {
    private static final Pattern FORGE_CLASS = Pattern.compile("net([./])minecraftforge\\1[A-Za-z0-9_$./]*[A-Za-z0-9_$]");
    private static final Pattern SRG = Pattern.compile("\\b(?:m_\\d+_|f_\\d+_|func_\\d+_[A-Za-z]+_?|field_\\d+_[A-Za-z]+_?)\\b");
    private static final Pattern MAP_CALL = Pattern.compile("\\b[A-Za-z_$][\\w$]*\\.map(?:Method|Field)\\s*\\(");

    private JsCoremods1201() {}

    /** The script paths {@code coremods.json} lists (empty when the jar has none or the file does not parse). */
    static Set<String> scripts(byte[] coremodsJson) {
        Set<String> out = new LinkedHashSet<>();
        if (coremodsJson == null) return out;
        try {
            JsonElement root = JsonParser.parseString(new String(coremodsJson, StandardCharsets.UTF_8));
            if (root.isJsonObject()) {
                for (var e : ((JsonObject) root).entrySet()) {
                    if (e.getValue().isJsonPrimitive()) out.add(strip(e.getValue().getAsString()));
                }
            }
        } catch (RuntimeException ex) {
            // not a coremod list
        }
        return out;
    }

    private static String strip(String path) {
        return path.startsWith("/") ? path.substring(1) : path;
    }

    /**
     * The script with 1.21.1 names.
     *
     * @param classes maps a slashed Forge 1.20.1 class name to its NeoForge 1.21.1 name (the transformer's renames, not its facades)
     * @param srg     SRG id to Mojang name
     */
    static String convert(String script, UnaryOperator<String> classes, Map<String, String> srg) {
        String s = script.replace("net.minecraftforge.coremod.api.ASMAPI", "net.neoforged.coremod.api.ASMAPI")
                .replace("net/minecraftforge/coremod/api/ASMAPI", "net/neoforged/coremod/api/ASMAPI");
        Matcher m = FORGE_CLASS.matcher(s);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String sep = m.group(1);
            String slashed = m.group().replace('.', '/');
            String mapped = classes.apply(slashed);
            String text = mapped == null ? m.group() : sep.equals(".") ? mapped.replace('/', '.') : mapped;
            m.appendReplacement(out, Matcher.quoteReplacement(text));
        }
        m.appendTail(out);
        s = out.toString();
        m = SRG.matcher(s);
        out = new StringBuilder();
        while (m.find()) {
            String named = srg.get(m.group());
            m.appendReplacement(out, Matcher.quoteReplacement(named != null ? named : m.group()));
        }
        m.appendTail(out);
        s = out.toString();
        return MAP_CALL.matcher(s).replaceAll(Matcher.quoteReplacement("(function (n) { return n; })("));
    }
}
