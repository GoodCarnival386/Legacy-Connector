package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import java.util.function.Predicate;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTestType;

/**
 * Forge 31's {@code OreConfiguration.Predicates.create(name, id, predicate)}: a mod's own ore filler (end stone), an enum constant then. The ores of 1.15
 * mods join the biomes as objects, so the predicate itself is asked; it cannot be written as data (the type is the always-true test's).
 */
public final class PredicateRuleTest1152 extends RuleTest {
    private final String name;
    private final Predicate<BlockState> predicate;

    private PredicateRuleTest1152(String name, Predicate<BlockState> predicate) {
        this.name = name;
        this.predicate = predicate;
    }

    public static RuleTest create(String constant, String name, Predicate<BlockState> predicate) {
        return new PredicateRuleTest1152(name, predicate);
    }

    @Override
    public boolean test(BlockState state, RandomSource random) {
        return state != null && predicate.test(state);
    }

    @Override
    protected RuleTestType<?> getType() {
        return RuleTestType.ALWAYS_TRUE_TEST;
    }

    @Override
    public String toString() {
        return "PredicateRuleTest1152[" + name + "]";
    }
}
