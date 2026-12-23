package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which locations the game bakes, for a bakery that lists none of them because it loads models on demand. */
class ModelBakeryCompatTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static boolean bakes(String id, String variant) {
        return ModelBakeryCompat.bakes(new ModelResourceLocation(ResourceLocation.parse(id), variant));
    }

    @Test
    void registeredItemsAndExistingBlockStates() {
        assertTrue(bakes("minecraft:stick", "inventory"));
        assertTrue(bakes("minecraft:stone", ""));
        assertTrue(bakes("minecraft:oak_log", "axis=x"));
    }

    /** A library waits for the missing model, the first one a bakery adds, to take the block state files. */
    @Test
    void theMissingModelIsAModelLocation() {
        var missing = ModelBakeryCompat.missingModelLocation();
        assertEquals(ModelLocationCompat.legacyLocation(ModelBakery.MISSING_MODEL_VARIANT), missing);
        assertEquals("missing", missing.getVariant());
        assertNotEquals(missing, ModelLocationCompat.legacyLocation(ModelResourceLocation.inventory(ResourceLocation.parse("minecraft:stick"))));
    }

    /** ModelBakeryBlockStates1201Mixin keeps the files at the first profiler section, which must come before the first model. */
    @Test
    void theBakeryOpensItsProfilerSectionBeforeItsFirstModel() throws Exception {
        var node = new org.objectweb.asm.tree.ClassNode();
        try (var in = ModelBakery.class.getResourceAsStream("ModelBakery.class")) {
            new org.objectweb.asm.ClassReader(in).accept(node, 0);
        }
        var init = node.methods.stream().filter(m -> m.name.equals("<init>")).toList();
        assertEquals(1, init.size());
        List<String> types = java.util.Arrays.stream(org.objectweb.asm.Type.getArgumentTypes(init.get(0).desc)).map(org.objectweb.asm.Type::getClassName).toList();
        assertEquals(List.of("java.util.Map", "java.util.Map"), types.subList(2, 4), "the second map is the block state files");
        List<String> calls = new java.util.ArrayList<>();
        for (var i : init.get(0).instructions) if (i instanceof org.objectweb.asm.tree.MethodInsnNode c) calls.add(c.name + c.desc);
        assertTrue(calls.indexOf("push(Ljava/lang/String;)V") >= 0);
        int model = 0;
        while (!calls.get(model).startsWith("registerModel(")) model++;
        assertTrue(calls.indexOf("push(Ljava/lang/String;)V") < model, String.valueOf(calls));
    }

    @Test
    void nothingElse() {
        assertFalse(bakes("mod:absent", "inventory"));
        assertFalse(bakes("mod:absent", ""));
        assertFalse(bakes("minecraft:oak_log", "axis=w"));
        assertFalse(bakes("minecraft:stick", "standalone"));
    }
}
