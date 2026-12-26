package legacyconnector.v1_6_4.net.minecraft.src;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.worldgen.OwnedGenerator;

/** What is learnt per generator class is learnt per mod for ModLoader mods (#747). */
class ModGeneratorTest {
    static class Ores extends BaseMod {
        @Override
        public String getVersion() {
            return "1";
        }

        @Override
        public void load() {}
    }

    static class Castle extends Ores {}

    @Test
    void theGeneratorOfAModStandsForThatModsClass() {
        Object ores = new ModLoader.ModGenerator(new Ores()), castle = new ModLoader.ModGenerator(new Castle());
        assertEquals(Ores.class, OwnedGenerator.classOf(ores));
        assertNotEquals(OwnedGenerator.classOf(ores), OwnedGenerator.classOf(castle));
        assertEquals(Object.class, OwnedGenerator.classOf(new Object()));
    }
}
