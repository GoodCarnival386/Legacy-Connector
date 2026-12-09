package org.kylepitcock.legacyconnector.loader.earlywindow;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.neoforged.fml.earlydisplay.DisplayWindow;
import net.neoforged.fml.earlydisplay.RenderElement;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * An early loading window in the style of the Forge loading screen of 1.7.10 and 1.12.2: white, the Mojang logo, the memory bar
 * and one red progress bar per loading phase ("title - message", step/steps). Chosen in {@code config/fml.toml} with
 * {@code earlyWindowProvider = "legacyconnector"}; the default stays FML's own window.
 *
 * <p>It is FML's window ({@link DisplayWindow}: the window, its OpenGL context, the hand-over to the game and the loading overlay
 * after it), with what it draws replaced: once FML has set its elements up, they are swapped for one element that paints the whole
 * frame ({@link LegacySplashPainter}). FML's element class takes a package-private initializer type, which Java source outside its
 * package cannot name, so that element's class is generated here (the JVM checks access to the classes an instruction names, not to
 * the types in a method's descriptor). If anything of it fails, FML's own screen stays.
 */
public class LegacySplashWindow extends DisplayWindow {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/EarlyWindow");
    public static final String NAME = "legacyconnector";

    private volatile boolean swapped;
    private volatile boolean failed;
    private volatile RenderElement element;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public Runnable start(String mcVersion, String forgeVersion) {
        Runnable r = super.start(mcVersion, forgeVersion);
        LegacySplashPainter.versions(mcVersion, forgeVersion);
        // FML sets its elements up on its render thread; take over as soon as they exist
        Thread watcher = new Thread(() -> {
            long until = System.nanoTime() + 60_000_000_000L;
            while (!swapped && !failed && System.nanoTime() < until) {
                takeOver();
                try {
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, "Legacy Connector early window");
        watcher.setDaemon(true);
        watcher.start();
        return r;
    }

    /**
     * FML's own version adds a read edge with {@code getClass().getModule().addReads(...)}; for this subclass that is another module than the
     * caller's, which Java refuses (IllegalCallerException, the game does not start). Same work, done from this module.
     */
    @Override
    public void updateModuleReads(ModuleLayer layer) {
        Module neoforge = layer.findModule("neoforge").orElseThrow();
        LegacySplashWindow.class.getModule().addReads(neoforge);
        try {
            Class<?> overlay = Class.forName(neoforge, "net.neoforged.neoforge.client.loading.NeoForgeLoadingOverlay");
            java.lang.reflect.Method newInstance = null;
            for (java.lang.reflect.Method m : overlay.getMethods()) {
                if (m.getName().equals("newInstance") && java.lang.reflect.Modifier.isStatic(m.getModifiers())) newInstance = m;
            }
            Field f = DisplayWindow.class.getDeclaredField("loadingOverlay");
            f.setAccessible(true);
            f.set(this, newInstance);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Legacy loading screen: cannot find NeoForge's loading overlay", e);
        }
    }

    @Override
    public void periodicTick() {
        if (!swapped) takeOver();
        super.periodicTick();
    }

    @Override
    public void addMojangTexture(int textureId) {
        LegacySplashPainter.mojangTexture(textureId);
        // once swapped, the legacy screen draws the logo itself (in the old red); FML's own element would cover it
        if (!swapped) super.addMojangTexture(textureId);
    }

    @Override
    public void render(int alpha) {
        if (!swapped) takeOver();
        super.render(alpha);
    }

    @Override
    public void close() {
        LegacySplashPainter.close();
        super.close();
    }

    /** Replaces FML's elements with the legacy screen once FML has made them. */
    @SuppressWarnings("unchecked")
    private synchronized void takeOver() {
        if (swapped || failed) return;
        try {
            Field f = DisplayWindow.class.getDeclaredField("elements");
            f.setAccessible(true);
            List<RenderElement> current = (List<RenderElement>) f.get(this);
            if (current == null) return; // not set up yet
            if (element == null) element = newElement();
            // a list the render thread may iterate while the main thread adds the Mojang logo element to it
            f.set(this, new CopyOnWriteArrayList<>(List.of(element)));
            swapped = true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed = true;
            LOG.warn("Legacy loading screen unavailable, FML's own stays: {}", e.toString());
        }
    }

    private static Class<?> elementClass;

    /** An element whose {@code render} paints the legacy screen. */
    private static synchronized RenderElement newElement() throws ReflectiveOperationException {
        if (elementClass == null) elementClass = MethodHandles.lookup().defineClass(elementBytes());
        Class<?> initializer = Class.forName("net.neoforged.fml.earlydisplay.RenderElement$Initializer", false, RenderElement.class.getClassLoader());
        Class<?> renderer = Class.forName("net.neoforged.fml.earlydisplay.RenderElement$Renderer", false, RenderElement.class.getClassLoader());
        // the element's own renderer is never used: render is overridden
        Object noRenderer = java.lang.reflect.Proxy.newProxyInstance(renderer.getClassLoader(), new Class<?>[] {renderer}, LegacySplashWindow::objectMethods);
        Object init = java.lang.reflect.Proxy.newProxyInstance(initializer.getClassLoader(), new Class<?>[] {initializer},
                (p, m, a) -> m.getName().equals("get") && m.getParameterCount() == 0 ? noRenderer : objectMethods(p, m, a));
        return (RenderElement) elementClass.getConstructor(Object.class).newInstance(init);
    }

    private static Object objectMethods(Object proxy, java.lang.reflect.Method m, Object[] args) {
        return switch (m.getName()) {
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> args != null && args.length == 1 && args[0] == proxy;
            case "toString" -> "LegacySplash" + m.getDeclaringClass().getSimpleName();
            default -> m.getReturnType() == boolean.class ? Boolean.FALSE : m.getReturnType().isPrimitive() && m.getReturnType() != void.class ? 0 : null;
        };
    }

    /**
     * {@code final class LegacySplashElement extends RenderElement}: a constructor taking the initializer as {@code Object} (an
     * interface type, which the verifier accepts any reference for) and {@code render(DisplayContext, int)} calling
     * {@link LegacySplashPainter#paint}.
     */
    private static byte[] elementBytes() {
        String self = Type.getInternalName(LegacySplashWindow.class).replace("LegacySplashWindow", "LegacySplashElement");
        String parent = Type.getInternalName(RenderElement.class);
        String context = "net/neoforged/fml/earlydisplay/RenderElement$DisplayContext";
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER, self, null, parent, null);
        MethodVisitor init = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "(Ljava/lang/Object;)V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitVarInsn(Opcodes.ALOAD, 1);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, parent, "<init>", "(Lnet/neoforged/fml/earlydisplay/RenderElement$Initializer;)V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        MethodVisitor render = cw.visitMethod(Opcodes.ACC_PUBLIC, "render", "(L" + context + ";I)Z", null, null);
        render.visitCode();
        render.visitVarInsn(Opcodes.ALOAD, 1);
        render.visitVarInsn(Opcodes.ILOAD, 2);
        render.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(LegacySplashPainter.class), "paint", "(L" + context + ";I)Z", false);
        render.visitInsn(Opcodes.IRETURN);
        render.visitMaxs(0, 0);
        render.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }
}
