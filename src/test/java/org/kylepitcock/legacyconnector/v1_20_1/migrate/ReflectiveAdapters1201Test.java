package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.ConfigFormat;
import java.lang.reflect.Method;
import java.nio.file.Path;
import legacyconnector.v1_20_1.ForgeApi1201;
import net.neoforged.fml.config.ModConfig;
import org.junit.jupiter.api.Test;

/** Reflective lookups of Forge 1.20.1 config members (Zeta's early config load) get stand-ins that take the receiver first. */
class ReflectiveAdapters1201Test {
    @Test
    void forgeConfigMembersHaveStandIns() {
        Method set = Round7Compat.findMethod(ModConfig.class, "setConfigData", CommentedConfig.class);
        assertNotNull(set);
        assertTrue(ReflectiveAdapters1201.isAdapter(set));
        assertEquals(2, set.getParameterCount());
        Method setup = ReflectiveAdapters1201.find(legacyconnector.v1_20_1.net.minecraftforge.fml.config.ConfigFileTypeHandler.class, "setupConfigFile",
                ModConfig.class, Path.class, ConfigFormat.class);
        assertNotNull(setup);
        assertEquals(boolean.class, setup.getReturnType());
        assertNull(ReflectiveAdapters1201.find(ModConfig.class, "getSpec"));
    }

    @Test
    void invokeHandsTheReceiverToTheStandInFirst() throws Exception {
        Method set = ReflectiveAdapters1201.find(ModConfig.class, "setConfigData", CommentedConfig.class);
        // a null config is ignored by the stand-in; a wrong argument layout would throw IllegalArgumentException
        assertNull(ForgeApi1201.methodInvoke(set, null, CommentedConfig.inMemory()));
    }

    @Test
    void otherMethodsAreInvokedUnchanged() throws Exception {
        Method length = String.class.getMethod("length");
        assertEquals(3, ForgeApi1201.methodInvoke(length, "abc"));
    }
}
