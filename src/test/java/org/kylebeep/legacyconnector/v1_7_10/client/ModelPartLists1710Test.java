package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

/** The private side of a model part that mods with parts of their own use: compileDisplayList, compiled and displayList (1.7.10 and 1.12.2). */
class ModelPartLists1710Test {
    private static void check(Class<?> part, Object made) throws ReflectiveOperationException {
        Method compile = part.getDeclaredMethod("compileDisplayList", float.class);
        compile.setAccessible(true);
        compile.invoke(made, 0.0625F);
        var compiled = part.getDeclaredField("compiled");
        var list = part.getDeclaredField("displayList");
        compiled.setAccessible(true);
        list.setAccessible(true);
        assertTrue(compiled.getBoolean(made));
        assertTrue(DisplayLists.exists(list.getInt(made)), "a list that can be called");
    }

    @Test
    void aModCompilesThePartItself() throws ReflectiveOperationException {
        check(legacyconnector.v1_7_10.net.minecraft.client.model.ModelRenderer.class,
                new legacyconnector.v1_7_10.net.minecraft.client.model.ModelRenderer(new legacyconnector.v1_7_10.net.minecraft.client.model.ModelBase() {}));
        check(legacyconnector.v1_12_2.net.minecraft.client.model.ModelRenderer.class,
                new legacyconnector.v1_12_2.net.minecraft.client.model.ModelRenderer(new legacyconnector.v1_12_2.net.minecraft.client.model.ModelBase() {}));
    }

    @Test
    void theListRunsWithEveryCall() {
        int[] drawn = {0};
        int list = DisplayLists.part(() -> drawn[0]++);
        for (int n = 0; n < 5; n++) DisplayLists.call(list);
        assertEquals(5, drawn[0]);
        DisplayLists.delete(list, 1);
    }
}
