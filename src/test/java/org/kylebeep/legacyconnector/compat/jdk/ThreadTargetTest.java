package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

/** {@code Thread.target} is gone since Java 19; add-ons of ComputerCraft read it to tell whether they run on a Lua thread. */
class ThreadTargetTest {
    @Test
    void theRunnableOfAThread() throws ReflectiveOperationException {
        Field target = ReflectionCompat.getDeclaredField(Thread.class, "target");
        ReflectionCompat.setAccessible(target, true);
        assertEquals(Runnable.class, target.getType());
        Runnable work = () -> { };
        assertSame(work, ReflectionCompat.get(target, new Thread(work)));
        assertNull(ReflectionCompat.get(target, new Thread("none")));
    }
}
