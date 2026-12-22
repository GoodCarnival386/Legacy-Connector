package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Vanilla sound names of 1.8's sounds.json (1.7.10's plus the mobs 1.8 added) reach a sound event the game has. */
class SoundNames1710Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test void everyVanillaNameIsAnEventOfTheGame() throws Exception {
        TreeSet<String> missing = new TreeSet<>();
        try (var in = SoundNames1710Test.class.getResourceAsStream("/legacyconnector/sounds-189.tsv")) {
            for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String name = line.split("\t")[0];
                if (name.startsWith("mob.guardian") || name.startsWith("mob.rabbit")) continue; // new in 1.8
                var event = SoundBridge.sound(name);
                if (event == null || !BuiltInRegistries.SOUND_EVENT.containsKey(event.getLocation())) missing.add(name);
            }
        }
        assertEquals(List.of(), List.copyOf(missing));
    }
}
