package org.kylepitcock.legacyconnector.compat.tinkers;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.GeneratorAdapter;

/**
 * Compat label, keyed by mod id {@code tconstruct}: subclasses of the 1.7.10 mod's extension classes ({@code ActiveToolMod}, {@code ItemModifier}),
 * which are not on this project's class path. Each overridden method calls a public static method that takes the same arguments.
 */
final class ToolModClasses1710 {
    private ToolModClasses1710() {}

    /**
     * An instance of a new subclass of {@code base}.
     *
     * @param methods base method name to the name of the static method of {@code hooks} with as many parameters
     * @param arguments what the base constructor gets: null (no arguments) or the string its last parameter takes; the others are empty
     */
    static Object create(String simpleName, Class<?> base, Class<?> hooks, Map<String, String> methods, String arguments) throws ReflectiveOperationException {
        String name = "legacyconnector/generated/" + simpleName, superName = Type.getInternalName(base);
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER, name, null, superName, null);
        var constructor = base.getDeclaredConstructors()[0];
        GeneratorAdapter init = new GeneratorAdapter(cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null), Opcodes.ACC_PUBLIC, "<init>", "()V");
        init.visitCode();
        init.loadThis();
        for (Class<?> p : constructor.getParameterTypes()) {
            if (p == String.class) init.push(arguments);
            else if (p.isArray()) {
                init.push(0);
                init.newArray(Type.getType(p.getComponentType()));
            } else init.push(0);
        }
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, superName, "<init>", Type.getConstructorDescriptor(constructor), false);
        init.returnValue();
        init.endMethod();
        for (var e : methods.entrySet()) {
            int made = 0;
            for (Method m : base.getMethods()) {
                if (!m.getName().equals(e.getKey())) continue;
                Method hook = null;
                for (Method h : hooks.getMethods())
                    if (h.getName().equals(e.getValue()) && Modifier.isStatic(h.getModifiers()) && h.getParameterCount() == m.getParameterCount()) hook = h;
                if (hook == null) continue;
                String desc = Type.getMethodDescriptor(m);
                GeneratorAdapter g = new GeneratorAdapter(cw.visitMethod(Opcodes.ACC_PUBLIC, m.getName(), desc, null, null), Opcodes.ACC_PUBLIC, m.getName(), desc);
                g.visitCode();
                g.loadArgs();
                g.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(hooks), hook.getName(), Type.getMethodDescriptor(hook), false);
                g.returnValue();
                g.endMethod();
                made++;
            }
            if (made == 0) throw new NoSuchMethodException(base.getName() + "." + e.getKey());
        }
        cw.visitEnd();
        byte[] bytes = cw.toByteArray();
        ClassLoader loader = new ClassLoader(base.getClassLoader()) {
            @Override
            protected Class<?> findClass(String wanted) throws ClassNotFoundException {
                if (!wanted.equals(name.replace('/', '.'))) throw new ClassNotFoundException(wanted);
                return defineClass(wanted, bytes, 0, bytes.length);
            }
        };
        return loader.loadClass(name.replace('/', '.')).getConstructor().newInstance();
    }
}
