package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.junit.jupiter.api.Test;

/**
 * Legacy code's {@code ModList.getAllScanData()} leaves out the layer's own mod file: its annotated plugins are written against the native library
 * builds, and a library's 1.20.1 fallback copy that found them could not link them (1.20.1 Jade in the ATM 9 survey: "Error loading plugin", then
 * "jade cannot run here").
 */
class LayerScanDataHidden1201Test {
    private static ModFileScanData scanOf(String modId) {
        IModInfo mod = (IModInfo) Proxy.newProxyInstance(IModInfo.class.getClassLoader(), new Class<?>[] {IModInfo.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getModId" -> modId;
                    case "toString" -> "mod " + modId;
                    default -> null;
                });
        IModFileInfo file = (IModFileInfo) Proxy.newProxyInstance(IModFileInfo.class.getClassLoader(), new Class<?>[] {IModFileInfo.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getMods" -> List.of(mod);
                    case "toString" -> "file " + modId;
                    case "hashCode" -> modId.hashCode();
                    case "equals" -> proxy == args[0];
                    default -> null;
                });
        ModFileScanData data = new ModFileScanData();
        data.addModFileInfo(file);
        return data;
    }

    @Test
    void theLayersOwnFileIsRecognisedAndAModsIsNot() {
        assertTrue(ForgeApiTail1201.isLayerFile(scanOf("legacyconnector")));
        assertFalse(ForgeApiTail1201.isLayerFile(scanOf("jade")));
    }
}
