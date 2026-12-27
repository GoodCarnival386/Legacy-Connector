package legacyconnector.v1_12_2.net.minecraft.world;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The rock in which a 1.12.2 mod's ore takes its deepslate form is the rock in which the game's own ores do. */
class DeepslateHost1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void tuffCountsAsDeepslate() {
        for (Block b : new Block[] {Blocks.DEEPSLATE, Blocks.TUFF}) assertTrue(World.mcc$deepslateHost(b.defaultBlockState()), b.toString());
        for (Block b : new Block[] {Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE, Blocks.AIR, Blocks.BEDROCK}) {
            assertFalse(World.mcc$deepslateHost(b.defaultBlockState()), b.toString());
        }
    }
}
