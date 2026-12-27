package org.kylebeep.legacyconnector.testsupport;

import java.lang.reflect.Field;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

/**
 * Gives the boxes of a legacy model the modern cube they are drawn with, whatever side they were built on. A box makes its cube only on a client, and which
 * side the test JVM is on depends on the tests that ran before. A cube that exists is left alone. The cube made here has the box's place and size, but not
 * its texture coordinates and not its grow value (a box made larger on all sides): do not measure a model with such boxes through it.
 */
public final class ModelCubes {
    private ModelCubes() {}

    /** Fills the missing cubes of every model the object holds in a field (1.7.10 and 1.12.2 models), and answers the object. */
    public static <T> T fill(T holder) throws ReflectiveOperationException {
        int boxes = 0;
        for (Class<?> c = holder.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                f.setAccessible(true);
                Object model = f.get(holder);
                if (model instanceof legacyconnector.v1_7_10.net.minecraft.client.model.ModelBase
                        || model instanceof legacyconnector.v1_12_2.net.minecraft.client.model.ModelBase) boxes += model(model);
            }
        }
        if (boxes == 0) throw new IllegalStateException(holder.getClass().getName() + " holds no model with boxes");
        return holder;
    }

    private static int model(Object model) throws ReflectiveOperationException {
        int boxes = 0;
        for (Object part : (List<?>) value(model, "boxList")) {
            for (Object box : (List<?>) value(part, "cubeList")) {
                boxes++;
                Field cube = field(box, "mcc$cube");
                if (cube.get(box) == null) cube.set(box, cube(box));
            }
        }
        return boxes;
    }

    private static ModelPart.Cube cube(Object box) throws ReflectiveOperationException {
        float x = (float) value(box, "posX1"), y = (float) value(box, "posY1"), z = (float) value(box, "posZ1");
        float w = (float) value(box, "posX2") - x, h = (float) value(box, "posY2") - y, d = (float) value(box, "posZ2") - z;
        return new ModelPart.Cube(0, 0, x, y, z, w, h, d, 0, 0, 0, false, 64, 64, EnumSet.allOf(Direction.class));
    }

    private static Object value(Object of, String name) throws ReflectiveOperationException {
        return field(of, name).get(of);
    }

    private static Field field(Object of, String name) throws ReflectiveOperationException {
        for (Class<?> c = of.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException above) {
                // declared higher up
            }
        }
        throw new NoSuchFieldException(of.getClass().getName() + "." + name);
    }
}
