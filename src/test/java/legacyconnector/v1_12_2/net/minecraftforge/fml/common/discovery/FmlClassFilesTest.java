package legacyconnector.v1_12_2.net.minecraftforge.fml.common.discovery;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FmlClassFilesTest {
    @Test
    void scalaModuleClassesAreNotScanned() {
        assertFalse(ASMDataTable.discovered("cn/academy/misc/media/MediaManagerInit$"));
        assertTrue(ASMDataTable.discovered("cn/academy/misc/media/MediaManagerInit"));
        assertTrue(ASMDataTable.discovered("a/Outer$Inner"));
        assertTrue(ASMDataTable.discovered("a/Init$$anon$1"));
    }
}
