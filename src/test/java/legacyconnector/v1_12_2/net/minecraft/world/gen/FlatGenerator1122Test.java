package legacyconnector.v1_12_2.net.minecraft.world.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2's superflat generator reads presets of every version and sets the sea level, the structures and the decoration they name. */
class FlatGenerator1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class Bare extends World {
        Bare() {
            super((LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class},
                    (proxy, method, args) -> method.getReturnType() == boolean.class ? (Object) false : method.getReturnType() == int.class ? (Object) 0 : null));
        }
    }

    private static Object field(ChunkGeneratorFlat generator, String name) throws ReflectiveOperationException {
        var f = ChunkGeneratorFlat.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(generator);
    }

    private static List<Integer> heights(String preset) {
        return FlatGeneratorInfo.createFlatGeneratorFromString(preset).getFlatLayers().stream().map(FlatLayerInfo::getLayerCount).toList();
    }

    @Test
    void presetsOfEveryVersion() {
        assertEquals(List.of(1, 2, 1), heights("7,2x3,2"));
        assertEquals(List.of(1, 2, 1), heights("2;7,2x3,2;1;village"));
        assertEquals(List.of(1, 2, 1), heights("3;minecraft:bedrock,2*minecraft:dirt,minecraft:grass;1;village"));
        var old = FlatGeneratorInfo.createFlatGeneratorFromString("7,2x3,2");
        assertEquals(Biome.getIdForBiome(Biomes.PLAINS), old.getBiome());
        assertEquals(Set.of("village"), old.getWorldFeatures().keySet());
        assertEquals(Map.of("size", "3", "distance", "12"),
                FlatGeneratorInfo.createFlatGeneratorFromString("3;minecraft:stone;2;village(size=3 distance=12),lake").getWorldFeatures().get("village"));
        assertEquals(FlatGeneratorInfo.getDefaultFlatGenerator().toString(), FlatGeneratorInfo.createFlatGeneratorFromString("4;minecraft:stone;1;").toString());
    }

    @Test
    void theSeaIsAsHighAsTheHighestBlock() {
        var world = new Bare();
        new ChunkGeneratorFlat(world, 1L, true, "3;minecraft:bedrock,10*minecraft:air,minecraft:stone,5*minecraft:air;1;");
        assertEquals(12, world.getSeaLevel());
    }

    @Test
    @SuppressWarnings("unchecked")
    void theStructuresItNames() throws Exception {
        String all = "3;minecraft:stone;1;village,biome_1,mineshaft,stronghold,oceanmonument,lake,lava_lake,dungeon,decoration";
        var generator = new ChunkGeneratorFlat(new Bare(), 1L, true, all);
        assertEquals(Set.of("Village", "Temple", "Mineshaft", "Stronghold", "Monument"), ((Map<String, ?>) field(generator, "structureGenerators")).keySet());
        assertTrue((boolean) field(generator, "hasDungeons"));
        assertTrue((boolean) field(generator, "hasDecoration"));
        assertTrue(((Map<String, ?>) field(new ChunkGeneratorFlat(new Bare(), 1L, false, all), "structureGenerators")).isEmpty());
    }

    @Test
    void anEmptyWorldIsDecoratedOnlyInTheVoid() throws Exception {
        assertEquals(false, field(new ChunkGeneratorFlat(new Bare(), 1L, true, "3;minecraft:air;1;decoration"), "hasDecoration"));
        assertEquals(true, field(new ChunkGeneratorFlat(new Bare(), 1L, true, "3;minecraft:air;" + Biome.getIdForBiome(Biomes.VOID) + ";decoration"), "hasDecoration"));
    }
}
