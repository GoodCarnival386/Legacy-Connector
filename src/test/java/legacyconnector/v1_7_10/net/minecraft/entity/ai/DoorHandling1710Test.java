package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.BlockDoor;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.DoorWalker1710;
import testmod1710.GridWorld1710;

/** 1.7.10's tasks at a wooden door: mods extend them and read the door the base class found. */
class DoorHandling1710Test {
    private GridWorld1710 world;
    private DoorWalker1710 mob;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void door() throws ReflectiveOperationException {
        world = Allocated.of(GridWorld1710.class).reset();
        world.setBlock(0, 64, 0, Blocks.wooden_door, 0, 3);
        world.setBlock(0, 65, 0, Blocks.wooden_door, 8, 3);
        mob = Allocated.of(DoorWalker1710.class).at(world, -0.5, 64, 0.5);
        Allocated.set(mob, Entity.class, "mcc$world", world);
    }

    private <T extends EntityAIDoorInteract> T at(T task) {
        task.entityPosX = 0;
        task.entityPosY = 65;
        task.entityPosZ = 0;
        task.doorBlock = assertInstanceOf(BlockDoor.class, Blocks.wooden_door);
        return task;
    }

    @Test
    void theDoorOpensAndShutsBehindTheMob() {
        var task = at(new EntityAIOpenDoor(mob, true));
        assertSame(mob, task.theEntity);
        task.startExecuting();
        assertEquals(4, world.getBlockMetadata(0, 64, 0));
        assertTrue(task.continueExecuting());
        mob.at(world, 1.5, 64, 0.5);
        for (int i = 0; i < 20; i++) {
            assertTrue(task.continueExecuting(), "open for a second");
            task.updateTask();
        }
        assertFalse(task.continueExecuting());
        task.resetTask();
        assertEquals(0, world.getBlockMetadata(0, 64, 0));
        assertFalse(at(new EntityAIOpenDoor(mob, false)).continueExecuting(), "one that leaves doors open is done at once");
    }

    @Test
    void breakingGoesOnForTwelveSecondsWhileTheDoorIsShutAndNear() {
        var task = at(new EntityAIBreakDoor(mob));
        assertTrue(task.continueExecuting());
        mob.at(world, -3.0, 64, 0.5);
        assertFalse(task.continueExecuting(), "too far");
        mob.at(world, -0.5, 64, 0.5);
        world.setBlockMetadataWithNotify(0, 64, 0, 4, 3);
        assertFalse(task.continueExecuting(), "somebody opened it");
    }

    /** Below hard the door still stands when the twelve seconds are over. */
    @Test
    void theDoorHoldsBelowHard() {
        var task = at(new EntityAIBreakDoor(mob));
        task.startExecuting();
        for (int i = 0; i < 240; i++) {
            assertTrue(task.continueExecuting(), "tick " + i);
            task.updateTask();
        }
        assertSame(Blocks.wooden_door, world.getBlock(0, 65, 0));
        task.updateTask();
        assertFalse(task.continueExecuting(), "done with it");
    }
}
