package org.kylebeep.legacyconnector.originalcheck;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/** An input written so that both worlds can build it anew for every call. */
interface Expr {
    Object in(Side side) throws Throwable;

    String show();

    static Expr of(Object value) {
        return expr(Render.plain(value), s -> value);
    }

    static Expr random(long seed) {
        return expr("Random(" + seed + ")", s -> new Random(seed));
    }

    static Expr constant(String type, String name) {
        return expr(simple(type) + "." + name, s -> {
            var f = s.type(type).getField(name);
            f.setAccessible(true);
            return f.get(null);
        });
    }

    static Expr create(String type, String[] parameters, Expr... args) {
        return expr("new " + simple(type) + show(args), s -> {
            Constructor<?> c = s.type(type).getDeclaredConstructor(s.types(parameters));
            c.setAccessible(true);
            return invoke(() -> c.newInstance(values(s, args)));
        });
    }

    /** {@code type.name(args)}, a static method. */
    static Expr call(String type, String name, String[] parameters, Expr... args) {
        return expr(simple(type) + "." + name + show(args), s -> {
            Method m = s.type(type).getMethod(name, s.types(parameters));
            m.setAccessible(true);
            return invoke(() -> m.invoke(null, values(s, args)));
        });
    }

    /** This object after {@code name(args)} was called on it; the answer of the call is dropped. */
    default Expr then(String name, String[] parameters, Expr... args) {
        return expr(show() + "." + name + show(args), s -> {
            Object o = in(s);
            Method m = o.getClass().getMethod(name, s.types(parameters));
            m.setAccessible(true);
            invoke(() -> m.invoke(o, values(s, args)));
            return o;
        });
    }

    static Expr array(String component, Expr... elements) {
        return expr(component + show(elements).replace('(', '[').replace(')', ']'), s -> {
            Object a = Array.newInstance(s.type(component), elements.length);
            for (int i = 0; i < elements.length; i++) Array.set(a, i, elements[i].in(s));
            return a;
        });
    }

    static Expr list(Expr... elements) {
        return expr("list" + show(elements), s -> new ArrayList<>(Arrays.asList(values(s, elements))));
    }

    interface Build {
        Object in(Side side) throws Throwable;
    }

    interface Invocation {
        Object run() throws Throwable;
    }

    static Expr expr(String show, Build build) {
        return new Expr() {
            @Override
            public Object in(Side side) throws Throwable {
                return build.in(side);
            }

            @Override
            public String show() {
                return show;
            }
        };
    }

    static Object invoke(Invocation call) throws Throwable {
        try {
            return call.run();
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    static Object[] values(Side s, Expr[] args) throws Throwable {
        Object[] out = new Object[args.length];
        for (int i = 0; i < out.length; i++) out[i] = args[i].in(s);
        return out;
    }

    static String show(Expr[] args) {
        return List.of(args).stream().map(Expr::show).collect(Collectors.joining(", ", "(", ")"));
    }

    static String simple(String type) {
        return type.substring(type.lastIndexOf('.') + 1);
    }
}
