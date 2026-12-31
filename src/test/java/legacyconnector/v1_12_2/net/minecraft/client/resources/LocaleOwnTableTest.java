package legacyconnector.v1_12_2.net.minecraft.client.resources;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod makes a {@code Locale} of its own and has it read a language: 1.12.2's rules for the lines, and nothing of the game's table. */
class LocaleOwnTableTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static IResourceManager files(Map<String, String> files) {
        return (IResourceManager) Proxy.newProxyInstance(LocaleOwnTableTest.class.getClassLoader(), new Class<?>[] {IResourceManager.class}, (self, method, args) -> {
            if (method.getName().equals("getResourceDomains")) return Set.of("amod", "other");
            if (!method.getName().equals("getAllResources")) throw new AssertionError(method.getName());
            String text = files.get(((ResourceLocation) args[0]).toString());
            if (text == null) throw new FileNotFoundException();
            return List.of(Proxy.newProxyInstance(LocaleOwnTableTest.class.getClassLoader(), new Class<?>[] {IResource.class}, (r, m, a) ->
                    m.getName().equals("getInputStream") ? (InputStream) new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)) : null));
        });
    }

    @Test
    void readsItsLanguagesOneOverTheOther() {
        var locale = new Locale();
        locale.loadLocaleDataFiles(files(Map.of("amod:lang/en_us.lang", "# words\na=one\nb=has %d of %2$.1f = x\nbroken\n",
                "amod:lang/de_de.lang", "a=eins\n", "other:lang/en_us.lang", "#PARSE_ESCAPES\nc=\\u00e4 %d\n")), List.of("en_us", "de_de"));
        assertEquals(Map.of("a", "eins", "b", "has %s of %2$s = x", "c", "\u00e4 %s"), locale.properties);
        assertEquals("eins", locale.formatMessage("a", new Object[0]));
        assertEquals("nothing", locale.formatMessage("nothing", new Object[0]));
        assertEquals("Format error: has %s of %2$s = x", locale.formatMessage("b", new Object[0]));
        assertTrue(locale.hasKey("c"));
        assertFalse(locale.hasKey("broken"));
        assertFalse(locale.isUnicode());
        assertFalse(new Locale().hasKey("c"), "the game's table has none of it");
    }

    @Test
    void aLanguageOfWideLettersIsUnicode() {
        var locale = new Locale();
        locale.loadLocaleDataFiles(files(Map.of("amod:lang/ru_ru.lang", "a=\u0436\u0436\u0436\n")), List.of("ru_ru"));
        assertTrue(locale.isUnicode());
    }
}
