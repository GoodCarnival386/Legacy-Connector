package legacyconnector.v1_7_10.cpw.mods.fml.common.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The annotation values as FML 1.7.10's reader left them: an enum inside an array is found under no name, not in the array. */
class AnnotationTable1710Test {
    @SuppressWarnings("unchecked")
    private static Map<String, Object> convert(Map<String, Object> scanned) throws ReflectiveOperationException {
        var m = ASMDataTable.class.getDeclaredMethod("convert", Map.class);
        m.setAccessible(true);
        try {
            return (Map<String, Object>) m.invoke(null, scanned);
        } catch (InvocationTargetException e) {
            throw new AssertionError(e.getCause());
        }
    }

    private static Object scanned(String value) {
        return new net.neoforged.fml.loading.modscan.ModAnnotation.EnumHolder("Lcpw/mods/fml/relauncher/Side;", value);
    }

    private static String value(Object holder) {
        return ((legacyconnector.v1_7_10.cpw.mods.fml.common.discovery.asm.ModAnnotation.EnumHolder) holder).getValue();
    }

    @Test
    void anEnumOfAnArrayIsUnderNoName() throws Exception {
        var info = convert(Map.of("side", List.of(scanned("CLIENT"))));
        assertEquals("CLIENT", value(info.get(null)));
        assertEquals(List.of(), info.get("side"));
    }

    @Test
    void theLastEnumOfAnArrayStays() throws Exception {
        assertEquals("SERVER", value(convert(Map.of("side", List.of(scanned("CLIENT"), scanned("SERVER")))).get(null)));
    }

    @Test
    void otherValuesKeepTheirNames() throws Exception {
        var info = convert(Map.of("phase", scanned("PRE"), "names", List.of("a", "b")));
        assertEquals("PRE", value(info.get("phase")));
        assertEquals(List.of("a", "b"), info.get("names"));
        assertFalse(info.containsKey(null));
    }
}
