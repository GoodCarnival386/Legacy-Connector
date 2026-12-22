package org.kylepitcock.legacyconnector.loader;

import cpw.mods.modlauncher.api.ITransformer;
import cpw.mods.modlauncher.api.ITransformerVotingContext;
import cpw.mods.modlauncher.api.TargetType;
import cpw.mods.modlauncher.api.TransformerVoteResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import net.neoforged.neoforgespi.coremod.ICoreMod;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client event classes on a dedicated server. Forge 1.16 to 1.20.1's {@code GuiScreenEvent}/{@code ScreenEvent} were plain classes that a server could
 * load, so a mod class that only NAMES them in a handler's signature (Quark's {@code ChestSearchingModule}, found by {@code Class.forName} of every
 * module) verified and loaded there. NeoForge 1.21.1 marks {@code ScreenEvent} {@code @OnlyIn(CLIENT)}, and {@code RuntimeDistCleaner} refuses to load a
 * marked class on a server, so such a mod failed to construct. On a dedicated server with hosted in-place (1.16.5 to 1.20.1) mods, this coremod removes
 * the class-level mark from every host class under {@code net/neoforged/neoforge/client/event/} that carries it (found by reading the host jar, not a
 * list): the events are loadable and never fired, handlers registered for them are quiet no-ops. Members keep their marks. Runtime only: the translated
 * jars (and their cache) do not change, and a client never runs this.
 */
public final class ServerClientEventsCoreMod implements ICoreMod {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ClientEvents");
    private static final String PACKAGE = "net/neoforged/neoforge/client/event/";
    private static final String ONLY_IN = "Lnet/neoforged/api/distmarker/OnlyIn;";

    @Override
    public Iterable<? extends ITransformer<?>> getTransformers() {
        try {
            if (!serverWithHostedMods()) return List.of();
            Set<String> names = markedClasses();
            if (names.isEmpty()) return List.of();
            LOG.info("Legacy Connector: {} client event class(es) of the host lose their client-only mark on this dedicated server, so legacy mods that name them load as on Forge", names.size());
            return List.of(new Unmark(names));
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("Legacy Connector: could not look for client event classes marked client-only: {}", e.toString());
            return List.of();
        }
    }

    private static boolean serverWithHostedMods() {
        String mods = LoaderFlags.FORGE1201_MODS.get();
        if (mods == null || mods.isEmpty()) return false;
        try {   // Dist is not on the loader's compile classpath
            return !"CLIENT".equals(String.valueOf(FMLLoader.class.getMethod("getDist").invoke(null)));
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    /** Binary names of the classes under the client event package whose class-level {@code @OnlyIn} the host jar carries. */
    private static Set<String> markedClasses() {
        Set<String> out = new HashSet<>();
        var list = net.neoforged.fml.loading.LoadingModList.get();
        if (list == null) return out;
        ModFileInfo info = list.getModFileById("neoforge");
        if (info == null) return out;
        Path dir = info.getFile().getSecureJar().getRootPath().resolve(PACKAGE);
        if (Files.notExists(dir)) return out;
        try (var files = Files.walk(dir)) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".class"))::iterator) {
                boolean[] marked = {false};
                try {
                    new ClassReader(Files.readAllBytes(p)).accept(new ClassVisitor(Opcodes.ASM9) {
                        @Override
                        public org.objectweb.asm.AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                            if (ONLY_IN.equals(descriptor)) marked[0] = true;
                            return null;
                        }
                    }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                } catch (IOException | RuntimeException e) {
                    continue;
                }
                if (marked[0]) {
                    String rel = dir.relativize(p).toString().replace('\\', '/');
                    out.add((PACKAGE + rel.substring(0, rel.length() - ".class".length())).replace('/', '.'));
                }
            }
        } catch (IOException e) {
            LOG.debug("Legacy Connector: could not list the client event classes", e);
        }
        return out;
    }

    private record Unmark(Set<String> names) implements ITransformer<ClassNode> {
        @Override
        public ClassNode transform(ClassNode input, ITransformerVotingContext context) {
            if (input.visibleAnnotations != null) input.visibleAnnotations.removeIf(a -> ONLY_IN.equals(a.desc));
            return input;
        }

        @Override
        public TransformerVoteResult castVote(ITransformerVotingContext context) {
            return TransformerVoteResult.YES;
        }

        @Override
        public Set<Target<ClassNode>> targets() {
            return names.stream().map(Target::targetClass).collect(Collectors.toSet());
        }

        @Override
        public TargetType<ClassNode> getTargetType() {
            return TargetType.CLASS;
        }

        @Override
        public String[] labels() {
            return new String[] {"legacyconnector", "server_client_events"};
        }
    }
}
