package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.time.DayOfWeek;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

/**
 * Forge's {@code Builder.define(path, enumConstant)}: the file stores the constant by name, so the value read back is a String. Defined as Forge
 * defined it, the spec rejects its own saved file (a correction on every load, a loop with the file watcher); {@code builderDefine} accepts it.
 */
class ConfigSpecs1201DefineEnumTest {
    @Test
    void anEnumDefaultAcceptsItsSavedName() {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ModConfigSpec.ConfigValue<?> day = ConfigSpecs1201.builderDefine(b, "day", DayOfWeek.MONDAY);
        ModConfigSpec spec = b.build();
        // a first load corrects and saves (the spec's comments go into the file); the reload reads the constant back by its name
        CommentedConfig saved = CommentedConfig.inMemory();
        spec.correct(saved);
        saved.set("day", "FRIDAY");
        assertTrue(spec.isCorrect(saved), "the name the file stores is a correct value");
        ConfigSpecs1201.specSetConfig(spec, saved);
        assertEquals(DayOfWeek.FRIDAY, day.get(), "the mod reads the constant, not its name");
    }

    @Test
    void aPlainDefineRejectedItsSavedName() {
        // what the mod's call did before the rewrite: the reason for it
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.define("day", (Object) DayOfWeek.MONDAY);
        ModConfigSpec spec = b.build();
        CommentedConfig saved = CommentedConfig.inMemory();
        spec.correct(saved);
        saved.set("day", "MONDAY");
        assertFalse(spec.isCorrect(saved));
    }

    @Test
    void otherDefaultsAreDefinedAsBefore() {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ModConfigSpec.ConfigValue<?> name = ConfigSpecs1201.builderDefine(b, java.util.List.of("a", "name"), "x");
        ModConfigSpec spec = b.build();
        CommentedConfig saved = CommentedConfig.inMemory();
        saved.set(java.util.List.of("a", "name"), "y");
        assertTrue(spec.isCorrect(saved));
        ConfigSpecs1201.specSetConfig(spec, saved);
        assertEquals("y", name.get());
    }
}
