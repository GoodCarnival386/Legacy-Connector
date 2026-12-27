package org.kylebeep.legacyconnector.loader.synth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/**
 * Armored Arms 1.12.2 draws through {@code RenderArmEvent} where that class exists (Cleanroom) and through {@code RenderHandEvent} on Forge. Its own code
 * for the first case made the layer synthesize the class, so it was found and the mod waited for an event nobody posts.
 */
class SynthNeverInGameTest {
    @ParameterizedTest
    @CsvSource({
        "V1_12_2, net/minecraftforge/client/event/RenderArmEvent, true",
        "V1_12_2, cpw/mods/fml/relauncher/FMLLaunchHandler, true",
        "V1_12_2, net/minecraftforge/client/event/RenderSpecificHandEvent, false",
        "V1_12_2, net/minecraft/client/renderer/WorldRenderer, false", // 1.8.9's
        "V1_12_2, net/minecraftforge/client/event/sound/PlaySoundEffectEvent, false", // 1.8.9's
        "VB1_7_3, net/minecraft/src/NFC, true", // another mod's, asked for by Class.forName to see whether it is installed
        "VB1_7_3, net/minecraft/src/ModLoader, false",
        "VB1_7_3, net/minecraft/src/forge/IUseItemFirst, false",
        "VB1_7_3, net/minecraft/block/Block, false",
        "V1_7_10, net/minecraftforge/fml/relauncher/FMLLaunchHandler, true",
        "V1_7_10, cpw/mods/fml/relauncher/FMLLaunchHandler, false",
        "V1_6_4, net/minecraftforge/fml/common/Loader, true",
        "V1_6_4, net/minecraft/util/IIcon, false", // 1.7.10's name of 1.6.4's Icon
        "V1_4_7, net/minecraftforge/fml/common/Loader, false", // nothing is claimed for the API that also hosts 1.0-1.3.2
    })
    void marksWhatTheGameNeverHad(LegacyVersion version, String legacyName, boolean never) {
        Map<String, ClassInfo> shim = new HashMap<>();
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), Opcodes.ACC_PUBLIC));
        SynthDemand demand = new SynthDemand();
        String name = version.synthPrefix() + legacyName;
        demand.addClass(name);
        byte[] bytes = new SynthJarBuilder(version, new ShimIndex(shim), getClass().getClassLoader(), demand).build().get(name);
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        assertEquals(never, node.visibleAnnotations != null
                && node.visibleAnnotations.stream().anyMatch(a -> a.desc.equals(SynthJarBuilder.NEVER_IN_GAME)));
    }
}
