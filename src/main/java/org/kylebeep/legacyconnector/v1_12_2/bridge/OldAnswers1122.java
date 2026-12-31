package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.command.CommandResultStats;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * What the game's commands answer, in the words of 1.12.2: a mod that runs a command as a sender of its own reads the message's key and arguments. An
 * answer that has no counterpart, or whose arguments the game does not tell any more, stays as it is.
 */
final class OldAnswers1122 {
    /** Today's key, the old one and which of today's arguments it had, in its order. */
    private record Old(String key, int... arguments) {}

    private static final Map<String, Old> KEYS = new HashMap<>();

    private static void key(String now, String old, int... arguments) {
        KEYS.put("commands." + now, new Old("commands." + old, arguments));
    }

    static {
        key("setblock.failed", "setblock.noChange");
        key("setblock.success", "setblock.success");
        key("fill.toobig", "fill.tooManyBlocks", 1, 0);
        key("fill.failed", "fill.failed");
        key("fill.success", "fill.success", 0);
        key("clone.toobig", "clone.tooManyBlocks", 1, 0);
        key("clone.overlap", "clone.noOverlap");
        key("clone.failed", "clone.failed");
        key("clone.success", "clone.success", 0);
        key("give.success.single", "give.success", 1, 0, 2);
        key("clear.success.single", "clear.success", 1, 0);
        key("clear.test.single", "clear.testing", 1, 0);
        key("clear.failed.single", "clear.failure", 0);
        key("kill.success.single", "kill.successful", 0);
        key("teleport.success.entity.single", "tp.success", 0, 1);
        key("teleport.success.location.single", "tp.success.coordinates", 0, 1, 2, 3);
        key("time.set", "time.set", 0);
        key("time.query", "time.query", 0);
        key("weather.set.clear", "weather.clear");
        key("weather.set.rain", "weather.rain");
        key("weather.set.thunder", "weather.thunder");
        key("gamerule.set", "gamerule.success", 0, 1);
        key("enchant.failed.entity", "enchant.cantEnchant");
        key("enchant.failed.incompatible", "enchant.cantEnchant");
        key("enchant.failed.itemless", "enchant.noItem");
        key("enchant.success.single", "enchant.success");
        key("effect.clear.everything.success.single", "effect.success.removed.all", 0);
        key("effect.clear.specific.success.single", "effect.success.removed", 0, 1);
        key("summon.success", "summon.success");
        key("summon.failed", "summon.failed");
        key("summon.failed.uuid", "summon.failed");
        key("summon.invalidPosition", "summon.outOfWorld");
        key("experience.add.points.success.single", "xp.success", 0, 1);
        key("experience.add.levels.success.single", "xp.success.levels", 0, 1);
        key("spawnpoint.success.single", "spawnpoint.success", 5, 0, 1, 2);
        key("setworldspawn.success", "setworldspawn.success", 0, 1, 2);
        key("playsound.success.single", "playsound.success", 0, 1);
    }

    private final String[] words;
    /** The last answer was told in the old words, so what the game adds to it (where in the line the fault is) is not told. */
    private boolean told;

    /** The answers of this line, as the mod wrote it. */
    OldAnswers1122(String line) {
        words = line.trim().split(" +");
        words[0] = words[0].toLowerCase(Locale.ROOT);
        if (words[0].startsWith("minecraft:")) words[0] = words[0].substring("minecraft:".length());
    }

    /** The message in the old words; null for one the old game did not tell. */
    ITextComponent old(Component message) {
        // a failure is an empty red text with the message in it
        boolean failed = message.getContents() == PlainTextContents.EMPTY && message.getSiblings().size() == 1
                && message.getStyle().getColor() != null && message.getStyle().getColor().getValue() == net.minecraft.ChatFormatting.RED.getColor();
        Component said = failed ? message.getSiblings().get(0) : message;
        if (failed && told && pointsAtTheLine(said)) return null;
        ITextComponent old = said.getContents() instanceof TranslatableContents words ? old(words) : null;
        told = old != null;
        if (old == null) return Texts1122.legacy(message);
        if (failed) old.getStyle().setColor(TextFormatting.RED);
        return old;
    }

    private static boolean pointsAtTheLine(Component said) {
        for (Component part : said.getSiblings()) if (part.getContents() instanceof TranslatableContents t && t.getKey().equals("command.context.here")) return true;
        return false;
    }

    private ITextComponent old(TranslatableContents said) {
        String key = said.getKey();
        Object[] now = said.getArgs();
        if (key.startsWith("command.unknown.") || key.startsWith("command.expected.") || key.startsWith("parsing."))
            return VANILLA.contains(words[0]) ? new TextComponentTranslation("commands.generic.usage", new TextComponentTranslation("commands." + words[0] + ".usage")) : null;
        if (key.equals("argument.pos.unloaded") || key.equals("argument.pos.outofworld")) return switch (words[0]) {
            case "setblock", "fill", "clone", "summon" -> new TextComponentTranslation("commands." + words[0] + ".outOfWorld");
            default -> null;
        };
        if (key.equals("commands.time.set") && words.length > 2 && words[1].equals("add") && words[2].matches("\\d+"))
            return new TextComponentTranslation("commands.time.added", Integer.valueOf(words[2]));
        Old old = KEYS.get(key);
        if (old == null) return null;
        String name = old.key;
        Object[] arguments = new Object[old.arguments.length];
        for (int i = 0; i < arguments.length; i++) {
            if (old.arguments[i] >= now.length) return null;
            Object argument = now[old.arguments[i]];
            arguments[i] = argument instanceof Component text ? Texts1122.legacy(text) : argument;
        }
        if (words[0].equals("teleport") && name.equals("commands.tp.success.coordinates")) name = "commands.teleport.success.coordinates";
        if (name.equals("commands.xp.success.levels") && arguments[0] instanceof Integer levels && levels < 0) {
            name = "commands.xp.success.negative.levels";
            arguments[0] = -levels;
        }
        return new TextComponentTranslation(name, arguments);
    }

    /** Commands whose usage line has the name {@code commands.<command>.usage}. */
    private static final java.util.Set<String> VANILLA = java.util.Set.of("setblock", "fill", "clone", "give", "clear", "kill", "tp", "teleport", "time", "weather", "gamemode",
            "gamerule", "difficulty", "enchant", "effect", "summon", "xp", "spawnpoint", "setworldspawn", "playsound");

    /** A message of the command handler itself. */
    static ITextComponent failure(String key) {
        var text = new TextComponentTranslation(key);
        text.getStyle().setColor(TextFormatting.RED);
        return text;
    }

    /** What the command's result counts (the statistics of a sender), or null. */
    static CommandResultStats.Type counted(String line) {
        String[] words = line.trim().split(" +");
        return switch (words[0].toLowerCase(Locale.ROOT)) {
            case "setblock", "fill", "clone" -> CommandResultStats.Type.AFFECTED_BLOCKS;
            case "clear", "enchant" -> CommandResultStats.Type.AFFECTED_ITEMS;
            case "gamerule" -> CommandResultStats.Type.QUERY_RESULT;
            case "time" -> words.length > 1 && words[1].equals("query") ? CommandResultStats.Type.QUERY_RESULT : null;
            default -> null;
        };
    }
}
