package org.kylepitcock.legacyconnector.mixinplugin.late;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A legacy mod's mixin on a legacy API class keeps the injectors MixinExtras completes after the mixins were applied (#717: So Many Enchantments'
 * {@code @WrapOperation} with a {@code @Local} on EntityArrow gave a class that failed verification, others were lost without a word). The frames
 * the plugin computes again for such a class must not replace the methods those injectors still have to change.
 */
class LateInjectorsOnShimsTest {
    private static final String FIXTURE = "legacyconnector/v1_12_2/latefixture/";
    private static final String MOD_CONFIG = "legacyconnector.legacy.latefixture.json";
    private static final String EXPECTED = "wrap <skeleton>;launch 23.0 2.0;condition somebody;";

    /** The order a game has when the layer's config is read first: the plugin's postApply runs before MixinExtras'. */
    @Test
    void theLayerBeforeMixinExtras(@TempDir Path dir) throws Exception {
        String out = run(dir, "plugin.json", "mixinextras.init.mixins.json", MOD_CONFIG);
        assertTrue(out.indexOf("LegacyMixinPlugin$Extension") < out.indexOf("LateInjectionApplicatorExtension"), out);
        check(dir, out);
    }

    @Test
    void mixinExtrasBeforeTheLayer(@TempDir Path dir) throws Exception {
        String out = run(dir, "mixinextras.init.mixins.json", "plugin.json", MOD_CONFIG);
        assertTrue(out.indexOf("LateInjectionApplicatorExtension") < out.indexOf("LegacyMixinPlugin$Extension"), out);
        check(dir, out);
    }

    /** The steps of the living entity a 1.12.2 mod hooks (#717): the hooks fit the legacy class, and the layer knows which steps to run for it. */
    @Test
    void theStepsOfTheLivingEntityTakeAModsHooks(@TempDir Path dir) throws Exception {
        String out = run(dir, LivingStepsRun.class, "steps", "LivingStepsMixin", "plugin.json", "mixinextras.init.mixins.json", MOD_CONFIG);
        assertTrue(out.contains("walk=true totem=true armour=true update=false only=true fewer=false"), out);
        ClassNode node = new ClassNode();
        new ClassReader(Files.readAllBytes(dir.resolve("out.class"))).accept(node, 0);
        for (String[] step : new String[][] {{"frostWalk", "steps$walk"}, {"checkTotemDeathProtection", "steps$totem"}, {"damageEntity", "steps$armour"}}) {
            boolean calls = false;
            for (MethodNode m : node.methods) {
                if (!m.name.equals(step[0])) continue;
                for (var i : m.instructions) calls |= i instanceof org.objectweb.asm.tree.MethodInsnNode c && c.name.endsWith(step[1]);
            }
            assertTrue(calls, step[0] + " does not call the mod's hook: " + out);
        }
    }

    private static void check(Path dir, String out) throws Exception {
        assertTrue(out.contains("log=" + EXPECTED), out);
        ClassNode node = new ClassNode();
        new ClassReader(Files.readAllBytes(dir.resolve("out.class"))).accept(node, 0);
        List<String> bridges = new ArrayList<>();
        for (MethodNode m : node.methods) {
            if (!m.name.contains("late$wrap$mixinextras$bridge")) continue;
            Type[] args = Type.getArgumentTypes(m.desc);
            bridges.add(args.length + " " + args[args.length - 1].getClassName());
        }
        // self, x, y, the operation and the captured parameter, which MixinExtras hands over as a reference
        assertEquals(List.of("5 com.llamalad7.mixinextras.sugar.ref.LocalRef"), bridges, out);
    }

    /** Runs {@link LateMixinRun} in a new JVM; {@code dir/jar} stands for the translated mod's jar. */
    private static String run(Path dir, String... configs) throws Exception {
        return run(dir, LateMixinRun.class, "mixins", "LateTargetMixin", configs);
    }

    private static String run(Path dir, Class<?> main, String mixins, String mixinName, String... configs) throws Exception {
        Path jar = dir.resolve("jar");
        put(jar, "META-INF/legacyconnector/provenance.json", "{\"mods\":[{\"id\":\"latefixture\"}]}");
        put(jar, "META-INF/services/org.spongepowered.asm.service.IGlobalPropertyService", FixtureMixinService.Properties.class.getName());
        put(jar, "plugin.json", "{\"package\":\"" + FIXTURE.replace('/', '.') + "none.compat\",\"plugin\":"
                + "\"org.kylepitcock.legacyconnector.mixinplugin.LegacyMixinPlugin\",\"compatibilityLevel\":\"JAVA_21\",\"mixins\":[]}");
        put(jar, MOD_CONFIG, "{\"package\":\"" + FIXTURE.replace('/', '.') + mixins + "\",\"required\":false,\"compatibilityLevel\":\"JAVA_21\","
                + "\"mixins\":[\"" + mixinName + "\"],\"injectors\":{\"defaultRequire\":0}}");
        String mixin = FIXTURE + mixins + "/" + mixinName + ".class";
        try (InputStream in = LateInjectorsOnShimsTest.class.getClassLoader().getResourceAsStream(mixin)) {
            Files.createDirectories(jar.resolve(mixin).getParent());
            Files.write(jar.resolve(mixin), in.readAllBytes());
        }
        // the class path is longer than a Windows command line takes
        Path argFile = dir.resolve("args");
        String cp = (jar + File.pathSeparator + System.getProperty("java.class.path")).replace('\\', '/');
        Files.writeString(argFile, "-Xmx256m\n-Dmixin.service=" + FixtureMixinService.class.getName() + "\n-cp\n\"" + cp + "\"\n");
        List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "@" + argFile,
                main.getName(), dir.resolve("out.class").toString()));
        command.addAll(List.of(configs));
        Path log = dir.resolve("log.txt");
        Process p = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!p.waitFor(120, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            throw new AssertionError("timed out: " + Files.readString(log));
        }
        return Files.readString(log, StandardCharsets.UTF_8);
    }

    private static void put(Path root, String name, String text) throws Exception {
        Path file = root.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }
}
