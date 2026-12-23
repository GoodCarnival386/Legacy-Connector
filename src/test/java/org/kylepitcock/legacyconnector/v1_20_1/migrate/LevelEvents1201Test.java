package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LevelEvents1192;

/** The level events 1.21.1 dropped or renumbered, as the version of the sending mod had them. */
class LevelEvents1201Test {
    private static final BlockPos POS = new BlockPos(3, 64, 5);

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** A level of one kind of block that writes down what it is asked to show. */
    private static LevelAccessor level(List<String> log, BlockState state) {
        RandomSource random = RandomSource.create(1);
        return (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (p, m, a) -> switch (m.getName()) {
            case "getBlockState" -> state;
            case "getRandom" -> random;
            case "levelEvent" -> log.add("event " + a[1] + " " + a[3]) ? null : null;
            case "playSound" -> log.add(((SoundEvent) a[2]).getLocation().getPath() + " " + a[3] + " " + a[4]) ? null : null;
            case "addParticle" -> log.add("particle") ? null : null;
            default -> throw new UnsupportedOperationException(m.toString());
        });
    }

    private static List<String> of1201(int type, int data) {
        List<String> log = new ArrayList<>();
        LevelEvents1201.levelEvent(level(log, Blocks.STONE.defaultBlockState()), type, POS, data);
        return log;
    }

    private static List<String> of1192(int type, int data) {
        List<String> log = new ArrayList<>();
        LevelEvents1192.levelEvent(level(log, Blocks.STONE.defaultBlockState()), type, POS, data);
        return log;
    }

    @Test
    void doorsSoundForOlderModsOnly() {
        assertEquals(List.of("block.iron_door.open BLOCKS 1.0"), of1192(1005, 0));
        assertEquals(List.of("block.iron_door.close BLOCKS 1.0"), of1192(1011, 0)); // 1.21.1: stops a jukebox song
        assertEquals(List.of("block.fence_gate.close BLOCKS 1.0"), of1192(1014, 0));
        assertEquals(List.of("block.iron_trapdoor.open BLOCKS 1.0"), of1192(1037, 0));
        assertEquals(List.of("event 1005 0"), of1201(1005, 0)); // nothing in 1.20.1, nothing in 1.21.1
        assertEquals(List.of("event 1011 0"), of1201(1011, 0)); // stops the record in both
    }

    @Test
    void anItemThatIsNoDiscStopsTheRecordUpTo1192AndDoesNothingIn1201() {
        assertEquals(List.of("event 1011 0"), of1192(1010, 0));
        assertEquals(List.of("event 1011 0"), of1192(1010, Item.getId(Items.STICK)));
        assertEquals(List.of(), of1201(1010, Item.getId(Items.STICK)));
        assertTrue(LevelEvents1201.isDisc(Item.getId(Items.MUSIC_DISC_CAT)));
    }

    @Test
    void growthAndTheEnderEye() {
        assertEquals(List.of("event 2005 0"), of1201(2005, 0));
        assertEquals(List.of("event 2005 15", "item.bone_meal.use BLOCKS 1.0"), of1201(1505, 15));
        assertEquals(List.of("entity.ender_eye.launch NEUTRAL 1.0"), of1201(1003, 0));
        assertEquals(List.of("event 2001 7"), of1201(2001, 7));
        assertEquals(of1201(1505, 0), of1192(1505, 0));
    }

    @Test
    void particlesAsTheOldGameCountedThem() {
        assertEquals(1 + 45, particles(Blocks.STONE.defaultBlockState(), 0)); // 0 is 15, three times that over a solid block
        assertEquals(1 + 30, particles(Blocks.WATER.defaultBlockState(), 10));
        assertEquals(1 + 10, particles(Blocks.OAK_FENCE.defaultBlockState(), 10)); // not bonemealable: 1.21.1 shows none
        assertEquals(0, particles(Blocks.AIR.defaultBlockState(), 10));
    }

    private static int particles(BlockState state, int count) {
        List<String> log = new ArrayList<>();
        LevelEvents1201.addGrowthParticles(level(log, state), POS, count);
        return log.size();
    }
}
