package org.kylebeep.legacyconnector.core.worldgen;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Ends a legacy generator's run at the write that settles that nothing of it stays. Mods note down what they build as they build it, in lists of their own
 * that no block's removal clears (ChromatiCraft's list of pylons, which its finder and its markers read): a run that went on to its end left a note of a
 * structure that never stood. Thrown out of the generator and caught by the code that started the run, never further.
 *
 * <p>An {@code Error} without a stack trace, so that a mod's {@code catch (Exception)} does not take it for a failure of its own.
 */
public final class StoppedRun extends Error {
    private static final long serialVersionUID = 1L;

    /** The run this ends: its journal or its marker, compared by identity. */
    final transient Object run;

    public StoppedRun(Object run) {
        super("legacy generation stopped: nothing of it stays", null, false, false);
        this.run = run;
    }

    public boolean ends(Object run) {
        return this.run == run;
    }

    /**
     * The mod's own call of a run that may be stopped: its on/off fields, and what its code sets or fills in static fields for the time of a run
     * ({@link GeneratorCode}), are read before it and put back when it is stopped. Belongs inside the mod's lock, right around the call: other threads run the same generator object, and outside the lock one would read or reset the flags of another's run.
     */
    public static void generating(Object generator, Runnable call) {
        var before = new Switches(generator);
        try {
            call.run();
        } catch (StoppedRun stop) {
            before.restore();
            throw stop;
        }
    }

    /** {@link #generating} for a call with an answer. */
    public static boolean stoppable(Object generator, java.util.function.BooleanSupplier call) {
        boolean[] answer = new boolean[1];
        generating(generator, () -> answer[0] = call.getAsBoolean());
        return answer[0];
    }

    /** Whether the generator's code places ore veins with the game's own class, alone or beside what it builds: it is not to be stopped at a building. */
    public static boolean placesVeins(Object generator) {
        return GeneratorCode.veins(generator);
    }

    /**
     * The on/off fields of a generator before a run. One that sets a flag for the time of its run (Mariculture's coral reefs) does not come to clear it when
     * the run is stopped: {@link #restore} does. The same for the static fields its code uses so, in its own class or another of its mod (a flag that keeps
     * a many-block machine from checking itself while it is set down), and for the lists it clears at the end of its run.
     */
    static final class Switches {
        private static final ClassValue<List<Field>> FIELDS = new ClassValue<>() {
            @Override
            protected List<Field> computeValue(Class<?> type) {
                List<Field> out = new ArrayList<>();
                for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
                    try {
                        for (Field f : c.getDeclaredFields()) {
                            if (f.getType() != boolean.class || Modifier.isFinal(f.getModifiers())) continue;
                            f.setAccessible(true);
                            out.add(f);
                        }
                    } catch (RuntimeException | LinkageError e) {
                        // a class whose fields cannot be listed: its flags stay as the run left them
                    }
                }
                return List.copyOf(out);
            }
        };

        private final Object generator;
        private final List<Field> fields;
        private final boolean[] before;
        private final GeneratorCode.Facts code;
        private final Object[] set;
        /** The code's lists and maps that held nothing: a stopped run leaves them so. One that held something already is not known item by item. */
        private final List<Object> empty = new ArrayList<>(0);

        Switches(Object generator) {
            this.generator = generator;
            this.fields = FIELDS.get(generator.getClass());
            this.before = new boolean[fields.size()];
            for (int i = 0; i < before.length; i++) {
                try {
                    before[i] = fields.get(i).getBoolean(generator);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e); // made accessible above
                }
            }
            this.code = GeneratorCode.of(generator);
            this.set = new Object[code.switches().size()];
            for (int i = 0; i < set.length; i++) set[i] = read(code.switches().get(i), null);
            for (Field f : code.cleared()) {
                boolean shared = Modifier.isStatic(f.getModifiers());
                if (!shared && !f.getDeclaringClass().isInstance(generator)) continue;
                Object values = read(f, shared ? null : generator);
                if (values instanceof Collection<?> c && c.isEmpty() || values instanceof Map<?, ?> m && m.isEmpty()) empty.add(values);
            }
        }

        /** The field's value, {@link #UNREAD} when its class does not start here. */
        private static Object read(Field f, Object of) {
            try {
                return f.get(of);
            } catch (IllegalAccessException | LinkageError e) {
                return UNREAD;
            }
        }

        private static final Object UNREAD = new Object();

        void restore() {
            for (int i = 0; i < before.length; i++) {
                try {
                    if (fields.get(i).getBoolean(generator) != before[i]) fields.get(i).setBoolean(generator, before[i]);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
            for (int i = 0; i < set.length; i++) {
                Field f = code.switches().get(i);
                Object now = read(f, null);
                if (set[i] == UNREAD || now == UNREAD || (f.getType().isPrimitive() ? set[i].equals(now) : set[i] == now)) continue;
                try {
                    f.set(null, set[i]);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
            for (Object values : empty) {
                try {
                    if (values instanceof Collection<?> c) c.clear();
                    else ((Map<?, ?>) values).clear();
                } catch (RuntimeException e) {
                    // the mod's own kind of list: it stays as the run left it
                }
            }
        }
    }
}
