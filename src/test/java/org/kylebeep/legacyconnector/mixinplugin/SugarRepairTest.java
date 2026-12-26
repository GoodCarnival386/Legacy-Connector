package org.kylebeep.legacyconnector.mixinplugin;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SugarRepairTest {
    /** Against the real MixinExtras: a task it holds for a class is run once, in its priority order, when a mixin of that class fails. */
    @Test
    @SuppressWarnings("unchecked")
    void runsWhatMixinExtrasLeftForTheClass() throws ReflectiveOperationException {
        Class<?> extension = Class.forName(SugarRepair.EXTENSION);
        Field field = extension.getDeclaredField("POST_PROCESSING_TASKS");
        field.setAccessible(true);
        Constructor<?> task = Class.forName(SugarRepair.EXTENSION + "$Task").getDeclaredConstructor(int.class, Runnable.class);
        task.setAccessible(true);
        List<Integer> ran = new ArrayList<>();
        List<Object> tasks = new ArrayList<>();
        tasks.add(task.newInstance(2, (Runnable) () -> ran.add(2)));
        tasks.add(task.newInstance(1, (Runnable) () -> ran.add(1)));
        ((Map<String, List<Object>>) field.get(null)).put("test/Target", tasks);

        assertEquals(0, SugarRepair.finish(extension, "test/Other"));
        assertEquals(2, SugarRepair.finish(extension, "test/Target"));
        assertEquals(0, SugarRepair.finish(extension, "test/Target"), "not twice");
        assertEquals(2, ran.size());
    }
}
