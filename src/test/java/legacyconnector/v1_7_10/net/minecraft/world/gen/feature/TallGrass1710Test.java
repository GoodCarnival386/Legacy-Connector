package legacyconnector.v1_7_10.net.minecraft.world.gen.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Tall grass is set through the world, as 1.7.10 did: only there a plant past the generation region is kept for its chunk. */
class TallGrass1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** Ground up to y 63; writes nothing, and remembers what it was told to. */
    private static final class Plain extends World {
        final List<String> set = new ArrayList<>();

        Plain() {
            super((LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (proxy, method, args) -> {
                if (method.getName().equals("setBlock")) throw new AssertionError("past the world, straight into the region");
                return method.getReturnType() == boolean.class ? (Object) false : method.getReturnType() == int.class ? (Object) 0 : null;
            }));
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            return y > 63 ? Blocks.air : Blocks.grass;
        }

        @Override
        public boolean isAirBlock(int x, int y, int z) {
            return y > 63;
        }

        @Override
        public boolean setBlock(int x, int y, int z, Block block, int meta, int flags) {
            set.add(x + " " + y + " " + z + " " + meta + " " + flags);
            return true;
        }
    }

    @Test
    void everyPlantGoesThroughTheWorld() {
        var plant = new Block(legacyconnector.v1_7_10.net.minecraft.block.material.Material.plants) {
            @Override
            public boolean canBlockStay(World world, int x, int y, int z) {
                return y == 64;
            }
        };
        var world = new Plain();
        Random random = new Random(7), original = new Random(7);
        new WorldGenTallGrass(plant, 1).generate(world, random, 100, 80, -40);
        var want = new ArrayList<String>();
        for (int i = 0; i < 128; i++) {
            int x = 100 + original.nextInt(8) - original.nextInt(8), y = 63 + original.nextInt(4) - original.nextInt(4), z = -40 + original.nextInt(8) - original.nextInt(8);
            if (y == 64) want.add(x + " " + y + " " + z + " 1 2");
        }
        assertEquals(want, world.set);
        assertEquals(original.nextLong(), random.nextLong());
    }
}
