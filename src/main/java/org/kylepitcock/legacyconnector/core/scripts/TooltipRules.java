package org.kylepitcock.legacyconnector.core.scripts;

import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.minecraft.network.chat.Component;

/**
 * How {@link ScriptTooltips} entries change a tooltip, as CraftTweaker did: {@code clearTooltip} empties it (keeping the name line when
 * asked), {@code removeTooltip} drops the lines matching a regular expression, {@code addTooltip} appends a line and
 * {@code addShiftTooltip} appends its line while shift is held (its hint otherwise). Clears and removals run before additions, so a
 * script that clears and then adds shows its own lines.
 */
public final class TooltipRules {
    private TooltipRules() {}

    /** An entry with its stack test. */
    public record Rule<S>(Predicate<S> stacks, String kind, String text, String info) {}

    public static <S> void apply(List<Rule<S>> rules, S stack, List<Component> lines, boolean shift) {
        for (Rule<S> r : rules) {
            if (!r.kind().equals("clearTooltip") && !r.kind().equals("removeTooltip") || !r.stacks().test(stack)) continue;
            if (r.kind().equals("clearTooltip")) {
                boolean leaveName = "leaveName".equals(r.info());
                if (leaveName && !lines.isEmpty()) lines.subList(1, lines.size()).clear();
                else lines.clear();
            } else if (r.text() != null) {
                Pattern p;
                try {
                    p = Pattern.compile(r.text());
                } catch (PatternSyntaxException e) {
                    p = Pattern.compile(Pattern.quote(r.text()));
                }
                Pattern regex = p;
                // the name line stays: CraftTweaker matched the lines below it
                for (int i = lines.size() - 1; i >= 1; i--) {
                    if (regex.matcher(lines.get(i).getString()).find()) lines.remove(i);
                }
            }
        }
        for (Rule<S> r : rules) {
            if (!r.stacks().test(stack)) continue;
            if (r.kind().equals("addTooltip") && r.text() != null) lines.add(Component.literal(r.text()));
            else if (r.kind().equals("addShiftTooltip")) {
                if (shift && r.text() != null) lines.add(Component.literal(r.text()));
                else if (!shift && r.info() != null) lines.add(Component.literal(r.info()));
            }
        }
    }
}
