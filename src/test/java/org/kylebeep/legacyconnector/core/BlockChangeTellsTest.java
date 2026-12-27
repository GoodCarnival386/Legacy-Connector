package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** World listeners of old mods hear of every changed block once: a machine that remembers which blocks are soft digs on only then. */
class BlockChangeTellsTest {
    private static final BlockPos AT = new BlockPos(3, 70, -5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** What the level's notice does with the mixin, which no unit test has. */
    private static void notice(BlocksLevel level, int flags) {
        BlockChangeTells.changed(level, AT, Blocks.STONE.defaultBlockState(), Blocks.AIR.defaultBlockState(), flags);
    }

    @Test
    void a1710ListenerHearsOfAChangeTheGameMade() throws Exception {
        var level = BlocksLevel.of(Map.of()).withServer();
        List<String> heard = new ArrayList<>();
        var listener = new legacyconnector.v1_7_10.net.minecraft.world.IWorldAccess() {
            @Override
            public void markBlockForUpdate(int x, int y, int z) {
                heard.add(x + " " + y + " " + z);
            }
        };
        var world = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level);
        notice(level, 3);
        assertEquals(List.of(), heard, "nobody listens yet");
        world.addWorldAccess(listener);
        notice(level, 3);
        assertEquals(List.of("3 70 -5"), heard);
        BlockChangeTells.told(null, () -> notice(level, 3));
        assertEquals(1, heard.size(), "the caller has told them");
        world.removeWorldAccess(listener);
        notice(level, 3);
        assertEquals(1, heard.size());
    }

    /** A mod of one version marks a block: the mods of the other version hear of it, its own are not told twice. */
    @Test
    void onlyTheCallersVersionIsLeftOut() throws Exception {
        var level = BlocksLevel.of(Map.of()).withServer();
        List<String> heard = new ArrayList<>();
        BlockChangeTells.Teller mine = (l, pos, before, after, flags) -> { if (l == level) heard.add("mine"); };
        BlockChangeTells.Teller other = (l, pos, before, after, flags) -> { if (l == level) heard.add("other"); };
        BlockChangeTells.listen(mine);
        BlockChangeTells.listen(other);
        BlockChangeTells.told(mine, () -> notice(level, 3));
        assertEquals(List.of("other"), heard);
        BlockChangeTells.told(mine, () -> BlockChangeTells.told(other, () -> notice(level, 3)));
        assertEquals(1, heard.size(), "each has been told on the way");
        notice(level, 3);
        assertEquals(List.of("other", "mine", "other"), heard);
    }

    @Test
    void a1122ListenerHearsWhatChanged() throws Exception {
        var level = BlocksLevel.of(Map.of()).withServer();
        List<String> heard = new ArrayList<>();
        var world = org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.wrap((net.minecraft.world.level.LevelAccessor) level);
        var listener = (legacyconnector.v1_12_2.net.minecraft.world.IWorldEventListener) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {legacyconnector.v1_12_2.net.minecraft.world.IWorldEventListener.class}, (self, method, args) -> {
                    if (method.getName().equals("notifyBlockUpdate")) {
                        var pos = (legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos) args[1];
                        heard.add((args[0] == world) + " " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + args[4]);
                    }
                    return method.getName().equals("equals") ? self == args[0] : method.getName().equals("hashCode") ? 1 : null;
                });
        world.addEventListener(listener);
        notice(level, 3);
        assertEquals(List.of("true 3 70 -5 3"), heard);
        BlockChangeTells.told(null, () -> notice(level, 3));
        assertEquals(1, heard.size(), "the caller has told them");
    }
}
