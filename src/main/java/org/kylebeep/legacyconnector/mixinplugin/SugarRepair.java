package org.kylebeep.legacyconnector.mixinplugin;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinErrorHandler;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Finishes the handlers with sugar ({@code @Local}, {@code @Share}) of a class one of whose mixins failed to apply. MixinExtras takes the sugar
 * parameters off such a handler before it injects, and puts them into the code only after all injectors of the class are through. When an injector of
 * <em>any</em> mod throws in between, Mixin logs it and loads the class as it is, with every sugared handler of that class half made: a VerifyError in a
 * method of another mod (or of this layer) that had nothing to do with it. MixinExtras keeps what is left to do per class; the error handler does it.
 * Without MixinExtras's internals (another version) nothing is done, as before.
 */
public final class SugarRepair implements IMixinErrorHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger("LegacyConnector/Mixin");
    static final String EXTENSION = "com.llamalad7.mixinextras.sugar.impl.SugarPostProcessingExtension";

    @Override
    public ErrorAction onPrepareError(IMixinConfig config, Throwable th, IMixinInfo mixin, ErrorAction action) {
        return action;
    }

    @Override
    public ErrorAction onApplyError(String targetClassName, Throwable th, IMixinInfo mixin, ErrorAction action) {
        try {
            int done = finish(Class.forName(EXTENSION, true, SugarRepair.class.getClassLoader()), targetClassName.replace('.', '/'));
            if (done > 0) LOGGER.warn("A mixin of {} failed; the {} handler parameter(s) MixinExtras had left open there are filled in", targetClassName, done);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOGGER.warn("A mixin of {} failed, and what MixinExtras left open there could not be finished", targetClassName, e);
        }
        return action;
    }

    /** Runs, in MixinExtras's order, the tasks its extension still holds for the class; returns how many ran. */
    static int finish(Class<?> extension, String internalName) throws ReflectiveOperationException {
        Field field = extension.getDeclaredField("POST_PROCESSING_TASKS");
        field.setAccessible(true);
        Object tasks = ((Map<?, ?>) field.get(null)).remove(internalName);
        if (!(tasks instanceof List<?> list)) return 0;
        List<Comparable<Object>> sorted = new ArrayList<>();
        for (Object task : list) {
            @SuppressWarnings("unchecked")
            Comparable<Object> comparable = (Comparable<Object>) task;
            sorted.add(comparable);
        }
        Collections.sort(sorted);
        int done = 0;
        for (Object task : sorted) {
            Field body = task.getClass().getDeclaredField("body");
            body.setAccessible(true);
            try {
                ((Runnable) body.get(task)).run();
                done++;
            } catch (RuntimeException | LinkageError e) {
                // the one the failed injector left unusable; the others are independent of it
                LOGGER.debug("A sugar task of {} could not be run", internalName, e);
            }
        }
        return done;
    }
}
