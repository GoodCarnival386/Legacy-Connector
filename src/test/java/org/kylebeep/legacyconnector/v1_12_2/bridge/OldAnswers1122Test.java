package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_12_2.net.minecraft.command.CommandResultStats;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's own command sender hears the game's commands in the words of 1.12.2. */
class OldAnswers1122Test {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    /** As {@code CommandSourceStack.sendFailure} hands it over. */
    private static Component failure(Component said) {
        return Component.empty().append(said).withStyle(ChatFormatting.RED);
    }

    private static TextComponentTranslation words(ITextComponent text) {
        return (TextComponentTranslation) text;
    }

    @Test
    void failuresHaveTheOldKeys() {
        var same = words(new OldAnswers1122("setblock ~ ~ ~ stone").old(failure(Component.translatable("commands.setblock.failed"))));
        assertEquals("commands.setblock.noChange", same.getKey());
        assertEquals(TextFormatting.RED, same.getStyle().getColor());
        assertEquals("commands.fill.outOfWorld", words(new OldAnswers1122("fill 0 0 0 1 1 1 stone").old(failure(Component.translatable("argument.pos.unloaded")))).getKey());
        var large = words(new OldAnswers1122("fill 0 0 0 99 99 99 stone").old(failure(Component.translatable("commands.fill.toobig", 32768, 1000000))));
        assertEquals("commands.fill.tooManyBlocks", large.getKey());
        assertArrayEquals(new Object[] {1000000, 32768}, large.getFormatArgs());
    }

    @Test
    void successesHaveTheOldKeysAndArguments() {
        var given = words(new OldAnswers1122("give A stone 3").old(Component.translatable("commands.give.success.single", 3, Component.literal("[Stone]"), Component.literal("A"))));
        assertEquals("commands.give.success", given.getKey());
        assertEquals("[Stone]", ((ITextComponent) given.getFormatArgs()[0]).getUnformattedText());
        assertEquals(3, given.getFormatArgs()[1]);
        assertEquals("A", ((ITextComponent) given.getFormatArgs()[2]).getUnformattedText());
        assertEquals("commands.setblock.success", words(new OldAnswers1122("setblock 1 2 3 stone").old(Component.translatable("commands.setblock.success", 1, 2, 3))).getKey());
        assertArrayEquals(new Object[] {20}, words(new OldAnswers1122("time add 20").old(Component.translatable("commands.time.set", 6020))).getFormatArgs());
        var levels = words(new OldAnswers1122("xp -3L A").old(Component.translatable("commands.experience.add.levels.success.single", -3, "A")));
        assertEquals("commands.xp.success.negative.levels", levels.getKey());
        assertEquals(3, levels.getFormatArgs()[0]);
    }

    /** The old game told how a command is written and nothing more; today a second message shows the place in the line. */
    @Test
    void aWrongLineTellsTheUsage() {
        var answers = new OldAnswers1122("setblock here");
        var usage = words(answers.old(failure(Component.translatable("command.unknown.argument"))));
        assertEquals("commands.generic.usage", usage.getKey());
        assertEquals("commands.setblock.usage", ((TextComponentTranslation) usage.getFormatArgs()[0]).getKey());
        assertNull(answers.old(failure(Component.empty().append("setblock here").append(Component.translatable("command.context.here")))));
    }

    @Test
    void anAnswerWithoutACounterpartStays() {
        assertEquals("anything", new OldAnswers1122("someones command").old(Component.literal("anything")).getUnformattedText());
        assertEquals("some.key", words(new OldAnswers1122("someones command").old(Component.translatable("some.key"))).getKey());
    }

    @Test
    void whatIsCounted() {
        assertEquals(CommandResultStats.Type.AFFECTED_BLOCKS, OldAnswers1122.counted("setblock ~ ~ ~ stone"));
        assertEquals(CommandResultStats.Type.QUERY_RESULT, OldAnswers1122.counted("time query day"));
        assertNull(OldAnswers1122.counted("time set 0"));
    }
}
