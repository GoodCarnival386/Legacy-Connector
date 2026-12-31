package legacyconnector.v1_12_2.net.minecraft.entity.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** An eye of ender a mod's class extends aims as 1.12.2's does, and keeps the fields such a class sets by name. */
class EnderEyeAim1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    public static class OwnEye extends EntityEnderEye {
        OwnEye() {
            super((World) null);
        }
    }

    private static Object read(EntityEnderEye eye, String field) throws ReflectiveOperationException {
        var f = EntityEnderEye.class.getDeclaredField(field);
        f.setAccessible(true);
        return f.get(eye);
    }

    @Test
    void aPlaceFartherThanTwelveBlocksIsAimedAtInOneHop() throws Exception {
        var eye = new OwnEye();
        double y = eye.mcc$y();
        eye.moveTowards(new BlockPos(300, 40, 400));
        assertEquals(7.2D, (double) read(eye, "targetX"), 1.0E-6D);
        assertEquals(9.6D, (double) read(eye, "targetZ"), 1.0E-6D);
        assertEquals(y + 8.0D, (double) read(eye, "targetY"), 1.0E-6D);
    }

    @Test
    void aNearPlaceIsAimedAtItself() throws Exception {
        var eye = new OwnEye();
        eye.moveTowards(new BlockPos(3, 40, 4));
        assertEquals(3.0D, (double) read(eye, "targetX"));
        assertEquals(40.0D, (double) read(eye, "targetY"));
        assertEquals(4.0D, (double) read(eye, "targetZ"));
        assertEquals(0, read(eye, "despawnTimer"));
    }

    @Test
    void mostEyesAreDroppedAndSomeShatter() throws Exception {
        var eye = new OwnEye();
        int dropped = 0;
        for (int i = 0; i < 2000; i++) {
            eye.moveTowards(new BlockPos(3, 40, 4));
            if ((boolean) read(eye, "shatterOrDrop")) dropped++;
        }
        assertTrue(dropped > 1450 && dropped < 1750, "four of five are dropped, was " + dropped + " of 2000");
        assertFalse(eye.canBeAttackedWithItem());
    }
}
