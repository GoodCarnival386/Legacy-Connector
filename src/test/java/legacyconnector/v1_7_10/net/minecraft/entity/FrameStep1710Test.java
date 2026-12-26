package legacyconnector.v1_7_10.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/**
 * A mod moves the player for one frame and back (Morph lowers lastTickPosY, prevPosY and posY by the same step, #153). 1.7.10 had two separate fields;
 * on a client a write to lastTickPos also moves the modern camera's start, which must not make the step on prevPos count twice.
 */
class FrameStep1710Test {
    private static final class Plain extends Entity {
        Plain() {
            super((World) null);
        }

        @Override
        public void entityInit() {}

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {}

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {}
    }

    @BeforeAll
    static void boot() {
        net.minecraft.SharedConstants.tryDetectVersion();
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static RemotePlayer onAClient() throws ReflectiveOperationException {
        var level = Allocated.of(ClientLevel.class);
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        var u = (sun.misc.Unsafe) f.get(null);
        u.putBoolean(level, u.objectFieldOffset(net.minecraft.world.level.Level.class.getField("isClientSide")), true);
        var player = Allocated.of(RemotePlayer.class);
        Allocated.set(player, net.minecraft.world.entity.Entity.class, "level", level);
        player.xo = player.xOld = 3;
        player.yo = 148;
        player.yOld = 149;
        player.zo = player.zOld = 5;
        return player;
    }

    @Test
    void aStepOnBothFieldsMovesTheCameraOnce() throws ReflectiveOperationException {
        var modern = onAClient();
        var legacy = new Plain();
        legacy.mcc$entity = modern;
        for (int frame = 0; frame < 3; frame++) {
            Entity.mcc$set$lastTickPosY(legacy, Entity.mcc$get$lastTickPosY(legacy) - 0.75);
            Entity.mcc$set$prevPosY(legacy, Entity.mcc$get$prevPosY(legacy) - 0.75);
            assertEquals(148.25, modern.yOld, 1e-9);
            assertEquals(147.25, modern.yo, 1e-9);
            Entity.mcc$set$lastTickPosY(legacy, Entity.mcc$get$lastTickPosY(legacy) + 0.75);
            Entity.mcc$set$prevPosY(legacy, Entity.mcc$get$prevPosY(legacy) + 0.75);
            assertEquals(149, modern.yOld, 1e-9);
            assertEquals(148, modern.yo, 1e-9);
        }
    }

    /** A camera entity that only gets lastTickPos is still followed; the mod reads its own prevPos, and the next tick starts anew. */
    @Test
    void lastTickPosAloneStillMovesTheCamera() throws ReflectiveOperationException {
        var modern = onAClient();
        var legacy = new Plain();
        legacy.mcc$entity = modern;
        Entity.mcc$set$lastTickPosX(legacy, 10);
        Entity.mcc$set$lastTickPosX(legacy, 11);
        Entity.mcc$set$lastTickPosZ(legacy, 12);
        assertEquals(11, modern.xo);
        assertEquals(12, modern.zo);
        assertEquals(3, Entity.mcc$get$prevPosX(legacy));
        assertEquals(5, Entity.mcc$get$prevPosZ(legacy));
        modern.tickCount++;
        assertEquals(11, Entity.mcc$get$prevPosX(legacy));
    }
}
