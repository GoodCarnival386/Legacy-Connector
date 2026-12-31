package org.kylebeep.legacyconnector.mixinplugin.late;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

/**
 * Applies one of the layer's own mixins to a class of the game in a JVM of its own. Arguments: the file for the result, the config, the target
 * class. More target classes are written beside it, named by their simple names.
 */
public final class GameMixinRun {
    private GameMixinRun() {}

    public static void main(String[] args) throws Exception {
        MixinBootstrap.init();
        Method go = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
        go.setAccessible(true);
        go.invoke(null, MixinEnvironment.Phase.INIT);
        go.invoke(null, MixinEnvironment.Phase.DEFAULT);
        Mixins.addConfiguration(args[1]);
        var transformer = FixtureMixinService.factory().createTransformer();
        if (MixinEnvironment.getDefaultEnvironment().getActiveTransformer() == null) MixinEnvironment.getDefaultEnvironment().setActiveTransformer(transformer);
        com.llamalad7.mixinextras.MixinExtrasBootstrap.init();
        for (int i = 2; i < args.length; i++) {
            String target = args[i];
            Path file = i == 2 ? Path.of(args[0]) : Path.of(args[0]).resolveSibling(target.substring(target.lastIndexOf('.') + 1) + ".class");
            try (InputStream in = GameMixinRun.class.getClassLoader().getResourceAsStream(target.replace('.', '/') + ".class")) {
                Files.write(file, transformer.transformClassBytes(target, target, in.readAllBytes()));
            }
        }
    }
}
