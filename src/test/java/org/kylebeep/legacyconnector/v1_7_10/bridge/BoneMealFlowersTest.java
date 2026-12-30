package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraftforge.common.ForgeHooks;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.worldgen.LegacyFlowerFeature;
import testmod1710.Broken1710;
import testmod1710.OwnKinds1710;

/** The flowers bone meal grows on grass: BiomeGenBase.plantFlower in 1.7.10, ForgeHooks.plantGrass up to 1.6.4. */
class BoneMealFlowersTest {
    private final Broken1710.Yard yard = new Broken1710.Yard();

    @BeforeAll
    static void boot() {
        GameForTests.entities();
    }

    @BeforeEach
    void grass() {
        yard.setBlock(0, 63, 0, Blocks.grass, 0, 3);
        yard.setBlock(0, 64, 0, Blocks.air, 0, 3);
        yard.light = 15;
    }

    private Block grown() {
        return yard.getBlock(0, 64, 0);
    }

    private static BiomeGenBase own(int id) {
        var biome = new BiomeGenBase(id, false) {};
        biome.flowers.clear();
        biome.addFlower(Blocks.red_flower, 1, 10);
        return biome;
    }

    @Test
    void aModsBiomeGrowsItsOwn() throws Exception {
        var owner = BiomeGenBase.class.getDeclaredField("mcc$owner");
        owner.setAccessible(true);
        var biome = own(241);
        owner.set(biome, "testmod");
        assertTrue(biome.mcc$boneMealFlower(yard, new OwnKinds1710.Dice(0), 0, 64, 0));
        assertSame(Blocks.red_flower, grown());
        assertEquals(1, yard.getBlockMetadata(0, 64, 0));
        assertFalse(BiomeGenBase.plains.mcc$boneMealFlower(yard, new OwnKinds1710.Dice(0), 0, 64, 0));
    }

    @Test
    void aModsBiomeListsThem() throws Exception {
        var json = LegacyBiomes.class.getDeclaredMethod("biomeJson", BiomeGenBase.class);
        json.setAccessible(true);
        var steps = ((JsonObject) json.invoke(null, own(242))).getAsJsonArray("features");
        assertEquals(LegacyFlowerFeature.STEP + 1, steps.size());
        var last = steps.get(LegacyFlowerFeature.STEP).getAsJsonArray();
        assertEquals(LegacyFlowerFeature.ID, last.get(last.size() - 1).getAsString());
        Map<String, Supplier<byte[]>> files = new HashMap<>();
        new org.kylebeep.legacyconnector.core.pack.CoreData().contribute(net.minecraft.server.packs.PackType.SERVER_DATA, files);
        // the kind the game looks for, and nothing of it in the land
        assertEquals("minecraft:flower", file(files, "configured_feature").get("type").getAsString());
        assertEquals(0, file(files, "placed_feature").getAsJsonArray("placement").get(0).getAsJsonObject().get("count").getAsInt());
    }

    private static JsonObject file(Map<String, Supplier<byte[]>> files, String kind) {
        return JsonParser.parseString(new String(files.get("data/legacyconnector/worldgen/" + kind + "/legacy_flowers.json").get(), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    /** 10 weight of tulips, 20 of poppies... 102 in all are the game's own; the mod's 50 come after them. */
    @Test
    void whatAModAddsToTheGamesBiome() {
        var plains = BiomeGenBase.plains;
        var before = List.copyOf(plains.flowers);
        assertFalse(plains.mcc$plantAdded(yard, new OwnKinds1710.Dice(200), 0, 64, 0));
        try {
            plains.addFlower(Blocks.brown_mushroom, 0, 50);
            assertTrue(BiomeGenBase.mcc$flowersChanged());
            assertFalse(plains.mcc$plantAdded(yard, new OwnKinds1710.Dice(101), 0, 64, 0));
            assertTrue(yard.isAirBlock(0, 64, 0));
            plains.flowers.remove(plains.flowers.size() - 1);
            plains.addFlower(Blocks.red_flower, 1, 50);
            assertTrue(plains.mcc$plantAdded(yard, new OwnKinds1710.Dice(102), 0, 64, 0));
            assertSame(Blocks.red_flower, grown());
        } finally {
            plains.flowers.clear();
            plains.flowers.addAll(before);
        }
        assertFalse(BiomeGenBase.mcc$flowersChanged());
    }

    private static net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome(String id) {
        return net.minecraft.core.Holder.Reference.createStandAlone(new net.minecraft.core.HolderOwner<>() {},
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.parse(id)));
    }

    /** A biome the old game did not have reads as the plains there; what mods gave the plains does not grow in it. */
    @Test
    void whatIsAddedToThePlainsStaysOutOfOtherModsBiomes() {
        for (var added : List.of(LegacyBiomes.FLOWERS, org.kylebeep.legacyconnector.v1_12_2.bridge.LegacyBiomes1122.FLOWERS)) {
            int[] asked = new int[1];
            var level = (net.minecraft.world.level.WorldGenLevel) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[] {net.minecraft.world.level.WorldGenLevel.class}, (proxy, method, args) -> {
                        asked[0]++;
                        throw new IllegalStateException(method.getName());
                    });
            assertFalse(added.plantAdded(level, biome("othermod:meadow"), net.minecraft.core.BlockPos.ZERO));
            assertEquals(0, asked[0], "the land is not even looked at");
            org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () -> added.plantAdded(level, biome("minecraft:plains"), net.minecraft.core.BlockPos.ZERO));
        }
    }

    @Test
    void forgesGrassHasDandelionsAndPoppies() {
        for (int dice : new int[] {0, 19, 20, 29}) {
            yard.setBlock(0, 64, 0, Blocks.air, 0, 3);
            yard.rand = new OwnKinds1710.Dice(dice);
            ForgeHooks.plantGrass(yard, 0, 64, 0);
            assertSame(dice < 20 ? Blocks.yellow_flower : Blocks.red_flower, grown(), "" + dice);
        }
    }

    @Test
    void plantsAddedToAllGrass() throws Exception {
        var list = ForgeHooks.class.getDeclaredField("grassList");
        list.setAccessible(true);
        var flowers = List.<ConfiguredFeature<?, ?>>of();
        assertFalse(ForgeHooks.mcc$grassPlants());
        try {
            MinecraftForge.addGrassPlant(Blocks.red_flower, 1, 10);
            yard.rand = new OwnKinds1710.Dice(29);
            assertFalse(ForgeHooks.mcc$plantAdded(yard, 0, 64, 0));
            yard.rand = new OwnKinds1710.Dice(30);
            assertTrue(ForgeHooks.mcc$plantAdded(yard, 0, 64, 0));
            assertSame(Blocks.red_flower, grown());
            assertEquals(1, yard.getBlockMetadata(0, 64, 0));
            LegacyFlowerFeature.addSource(LegacyBiomes.FLOWERS);
            var asked = LegacyFlowerFeature.withAdded(flowers);
            assertNotSame(flowers, asked);
            assertSame(Feature.FLOWER, asked.get(0).feature());
            var patch = assertInstanceOf(RandomPatchConfiguration.class, asked.get(0).config());
            assertInstanceOf(LegacyFlowerFeature.class, patch.feature().value().feature().value().feature());
        } finally {
            ((List<?>) list.get(null)).clear();
        }
        assertSame(flowers, LegacyFlowerFeature.withAdded(flowers));
    }
}
