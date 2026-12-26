package org.kylebeep.legacyconnector.compat.kubejs.old;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Whether a KubeJS script was written for KubeJS of Minecraft 1.14 to 1.20.1. The answer comes from the script's text alone: names, calls and value forms
 * that only the old versions had, outside comments. A file with evidence for both sides is not old. A file without any is neutral: it follows its
 * folder ({@link #inOldScope}), because a copied old {@code kubejs} folder is full of files that hold only constants, functions or plain calls. A first
 * line {@code // legacyconnector: old} or {@code // legacyconnector: new} decides by hand. The rule is written down in docs/wiki/KubeJS-Scripts.md; keep
 * the two together.
 */
public final class ScriptAge {
    public enum Kind { OLD, NEW, NEUTRAL, UNCLEAR }

    /** What a file is, and the evidence for it (line numbers from 1). */
    public record Verdict(Kind kind, String reason) {}

    /** Whether a file runs in the old scope: an old one does, a neutral one when its {@code kubejs} folder has an old file, the others never. */
    public static boolean inOldScope(Kind kind, boolean folderHasOld) {
        return kind == Kind.OLD || kind == Kind.NEUTRAL && folderHasOld;
    }

    private record Sign(Pattern pattern, String what) {}

    /** The old event groups' members that KubeJS 2101 does not have (the rest of a group is the same in both). */
    private static final String GONE_EVENTS = "ItemEvents\\s*\\.\\s*(?:tooltip|armorTierRegistry)"
            + "|EntityEvents\\s*\\.\\s*hurt"
            + "|ServerEvents\\s*\\.\\s*(?:blockLootTables|chestLootTables|entityLootTables|fishingLootTables|genericLootTables|giftLootTables|customCommand|highPriorityData|lowPriorityData)"
            + "|ClientEvents\\s*\\.\\s*(?:highPriorityAssets|init|paintScreen|painterUpdated)"
            + "|StartupEvents\\s*\\.\\s*recipeSchemaRegistry"
            + "|WorldgenEvents\\s*\\.\\s*(?:add|remove)";

    /** Evidence in the code (string contents blanked). */
    private static final List<Sign> CODE = List.of(
            sign("(?<![\\w.$])onEvent\\s*\\(", "onEvent(...)"),
            sign("(?<![\\w.$])events\\s*\\.\\s*listen\\s*\\(", "events.listen(...)"),
            sign("(?<![\\w.$])(?:JEIEvents|REIEvents)\\s*\\.", "a JEI/REI event group"),
            sign("(?<![\\w.$])(?:" + GONE_EVENTS + ")\\s*\\(", "an event KubeJS 2101 does not have"),
            sign("\\.\\s*(?:withNBT|strongNBT|weakNBT|ignoreNBT|getNbtString|toResultJson)\\s*\\(", "an NBT call of the old item API"),
            sign("(?<![\\w.$])java\\s*\\(\\s*['\"]", "java('...')"),
            sign("(?<![\\w.$])settings\\s*\\.\\s*log\\w+\\s*=", "settings.log..."));

    /** Evidence in the contents of string literals. */
    private static final List<Sign> STRINGS = List.of(
            sign("^(?:\\d+x\\s+)?#forge:[a-z0-9_./\\-]*", "a forge: tag"),
            sign("^forge:(?:ingots|nuggets|dusts|ores|gems|plates|gears|rods|storage_blocks|raw_materials|crops|seeds|tools|armors|shears|dyes|stone|cobblestone|sand|glass|glass_panes|chests|leather|string|slimeballs|ender_pearls)(?:/|$)", "a forge: tag"),
            sign("^forge:(?:nbt|partial_nbt|mod_loaded|tag_empty|item_exists|conditional|add_features|remove_features|add_spawns|remove_spawns)$", "a Forge id"),
            sign("^net\\.minecraftforge\\.", "a Forge class"));

    /** Evidence that needs the code and the strings together: the text with only the comments blanked. */
    private static final List<Sign> TEXT = List.of(
            sign("(?<![\\w.$])Item\\s*\\.\\s*of\\s*\\(\\s*(?:'[^'\\n]*'|\"[^\"\\n]*\")\\s*,\\s*(?:\\d+\\s*,\\s*)?(?:'\\s*\\{|\"\\s*\\{|`\\s*\\{)", "Item.of(id, NBT text)"),
            sign("(?s)minecraft:crafting_shape(?:d|less)['\"].{0,600}?['\"]?result['\"]?\\s*:\\s*\\{\\s*['\"]?item['\"]?\\s*:", "a recipe result written as {item: ...}"));

    /** Names only KubeJS 2101 (or 1.21's item syntax) has. */
    private static final List<Sign> NEW_CODE = List.of(
            sign("(?<![\\w.$])RecipeViewerEvents\\s*\\.", "RecipeViewerEvents"),
            sign("(?<![\\w.$])ItemEvents\\s*\\.\\s*(?:modifyTooltips|dynamicTooltips)", "ItemEvents.modifyTooltips"),
            sign("(?<![\\w.$])ServerEvents\\s*\\.\\s*(?:generateData|registry|modifyRecipe\\w+|basicCommand|basicPublicCommand|specialRecipeSerializers)", "a 2101 server event"),
            sign("(?<![\\w.$])ClientEvents\\s*\\.\\s*generateAssets", "ClientEvents.generateAssets"),
            sign("(?<![\\w.$])EntityEvents\\s*\\.\\s*(?:beforeHurt|afterHurt)", "EntityEvents.beforeHurt"),
            sign("(?<![\\w.$])NativeEvents\\s*\\.", "NativeEvents"));
    private static final List<Sign> NEW_STRINGS = List.of(
            sign("^net\\.neoforged\\.", "a NeoForge class"),
            sign("^neoforge:", "a neoforge: id"),
            sign("^(?:\\d+x\\s+)?[a-z0-9_.\\-]+:[a-z0-9_./\\-]+\\[(?:[a-z0-9_.\\-]+:[a-z0-9_./\\-]+=|[a-z_]+=[^\\]]*[{\"'\\[(]"
                    + "|(?:damage|max_damage|max_stack_size|custom_model_data|repair_cost|rarity|potion_contents)=)", "an item with components"));  // not a block state

    private ScriptAge() {
    }

    private static Sign sign(String regex, String what) {
        return new Sign(Pattern.compile(regex), what);
    }

    /** The verdict of a script's lines. {@code marker} is the value of its {@code // legacyconnector:} line, or empty. */
    public static Verdict judge(String[] lines, String marker) {
        if ("old".equals(marker)) return new Verdict(Kind.OLD, "its legacyconnector line says old");
        if ("new".equals(marker)) return new Verdict(Kind.NEW, "its legacyconnector line says new");
        Text t = Text.of(String.join("\n", lines));
        String found = first(CODE, t.code);
        if (found == null) found = firstString(STRINGS, t);
        if (found == null) found = first(TEXT, t.uncommented);
        String modern = first(NEW_CODE, t.code);
        if (modern == null) modern = firstString(NEW_STRINGS, t);
        if (found == null) return modern == null ? new Verdict(Kind.NEUTRAL, "nothing only one side has") : new Verdict(Kind.NEW, modern);
        if (modern != null) return new Verdict(Kind.UNCLEAR, found + ", but also " + modern);
        return new Verdict(Kind.OLD, found);
    }

    private static String first(List<Sign> signs, String text) {
        for (Sign s : signs) {
            Matcher m = s.pattern.matcher(text);
            if (m.find()) return s.what + " (line " + line(text, m.start()) + ")";
        }
        return null;
    }

    private static String firstString(List<Sign> signs, Text t) {
        for (int i = 0; i < t.strings.size(); i++) {
            String body = t.strings.get(i);
            for (Sign s : signs) if (s.pattern.matcher(body).find()) return s.what + " (line " + line(t.code, t.at.get(i)) + ")";
        }
        return null;
    }

    private static int line(String text, int at) {
        int n = 1;
        for (int i = 0; i < at; i++) if (text.charAt(i) == '\n') n++;
        return n;
    }

    /** A script's text split by a small scanner: comments blanked, and string contents apart from the code (same offsets everywhere). */
    static final class Text {
        final String code;
        final String uncommented;
        final List<String> strings = new ArrayList<>();
        final List<Integer> at = new ArrayList<>();

        private Text(String code, String uncommented) {
            this.code = code;
            this.uncommented = uncommented;
        }

        static Text of(String src) {
            char[] code = src.toCharArray();
            char[] plain = src.toCharArray();
            List<String> strings = new ArrayList<>();
            List<Integer> at = new ArrayList<>();
            int n = code.length;
            char before = 0; // the last code character that is no blank: tells a division from a regular expression
            for (int i = 0; i < n; ) {
                char c = src.charAt(i);
                char next = i + 1 < n ? src.charAt(i + 1) : 0;
                if (c == '/' && (next == '/' || next == '*')) {
                    int end = next == '/' ? src.indexOf('\n', i) : src.indexOf("*/", i + 2);
                    end = end < 0 ? n : next == '/' ? end : end + 2;
                    blank(code, i, end);
                    blank(plain, i, end);
                    i = end;
                } else if (c == '"' || c == '\'' || c == '`' || c == '/' && startsRegex(before)) {
                    int end = i + 1;
                    boolean set = false;
                    while (end < n) {
                        char d = src.charAt(end);
                        if (d == '\\') end++;
                        else if (d == '\n' && c != '`') break;
                        else if (c == '/' && d == '[') set = true;
                        else if (c == '/' && d == ']') set = false;
                        else if (d == c && !set) break;
                        end++;
                    }
                    end = Math.min(end, n);
                    if (c != '/') {
                        strings.add(src.substring(i + 1, end));
                        at.add(i);
                    }
                    blank(code, i + 1, end);
                    before = c;
                    i = Math.min(end + 1, n);
                } else {
                    if (!Character.isWhitespace(c)) before = c;
                    i++;
                }
            }
            Text t = new Text(new String(code), new String(plain));
            t.strings.addAll(strings);
            t.at.addAll(at);
            return t;
        }

        private static boolean startsRegex(char before) {
            return before == 0 || "(,=:[!&|?{};+-*%<>~^".indexOf(before) >= 0;
        }

        private static void blank(char[] text, int from, int to) {
            for (int i = from; i < to && i < text.length; i++) if (text[i] != '\n') text[i] = ' ';
        }
    }
}
