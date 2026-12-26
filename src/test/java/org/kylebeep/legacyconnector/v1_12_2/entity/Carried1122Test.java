package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityFallingBlock;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityFireworkRocket;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Carried1122;

/** What a mod's boat, item frame, rocket and anvil inherit from 1.12.2's own. */
class Carried1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** In a level with a server: the world asks it for its thread. */
    private static <T extends legacyconnector.v1_12_2.net.minecraft.entity.Entity> T hosted(Class<T> type) throws ReflectiveOperationException {
        return HostedMob1122.thing(type, org.kylebeep.legacyconnector.BlocksLevel.of(java.util.Map.of()).withWorldData().withServer().withDamage());
    }

    @Test
    void aBoatIsAskedForItsSeats() throws ReflectiveOperationException {
        var raft = hosted(Carried1122.Raft.class);
        var rider = hosted(Carried1122.Rocket.class);
        assertEquals(Boolean.TRUE, HostForwards1122.canFit(raft, rider.mcc$entity));
        assertEquals(null, HostForwards1122.canFit(rider, raft.mcc$entity), "nothing of its own to say");
    }

    @Test
    void aHitTakesTheItemOutOfAFrameFirst() throws ReflectiveOperationException {
        var frame = hosted(Carried1122.Frame.class);
        frame.setDisplayedItem(new ItemStack(Items.DIAMOND, 3));
        assertEquals(1, frame.getDisplayedItem().getCount());
        frame.setItemRotation(9);
        assertEquals(1, frame.getRotation());
        assertTrue(frame.getDataManager().isDirty(), "the clients are told");
        assertTrue(frame.attackEntityFrom(DamageSource.GENERIC, 1.0F));
        assertTrue(frame.getDisplayedItem().isEmpty());
        assertFalse(frame.mcc$entity.isRemoved(), "the frame stays");
    }

    @Test
    void aFrameTurnsWithItsStructureAndLightningLeavesIt() throws ReflectiveOperationException {
        var frame = hosted(Carried1122.Frame.class);
        var facing = legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.NORTH;
        legacyconnector.v1_12_2.net.minecraft.entity.EntityHanging.mcc$set$facingDirection(frame, facing);
        legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$set$rotationYaw(frame, 0.0F);
        assertEquals(270.0F, frame.getRotatedYaw(legacyconnector.v1_12_2.net.minecraft.util.Rotation.CLOCKWISE_90));
        assertEquals(legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.EAST, legacyconnector.v1_12_2.net.minecraft.entity.EntityHanging.mcc$get$facingDirection(frame));
        assertEquals(180.0F, frame.getMirroredYaw(legacyconnector.v1_12_2.net.minecraft.util.Mirror.FRONT_BACK));
        assertEquals(legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.WEST, legacyconnector.v1_12_2.net.minecraft.entity.EntityHanging.mcc$get$facingDirection(frame));
        frame.onStruckByLightning(null);
        assertFalse(frame.mcc$entity.isRemoved());
    }

    @Test
    void aTippedArrowLosesItsEffectsInTheGround() throws ReflectiveOperationException {
        var dart = hosted(testmod1122.Turned1122.Dart.class);
        assertEquals(-1, dart.getColor());
        dart.addEffect(new legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect(legacyconnector.v1_12_2.net.minecraft.init.MobEffects.POISON, 100));
        assertTrue(dart.getColor() != -1);
        assertTrue(dart.getDataManager().isDirty(), "the clients are told its colour");
        dart.lies(599);
        assertTrue(dart.getColor() != -1);
        dart.lies(600);
        assertEquals(-1, dart.getColor());
    }

    @Test
    void aRocketRisesAndBurnsOut() throws ReflectiveOperationException {
        var rocket = hosted(Carried1122.Rocket.class);
        EntityFireworkRocket.mcc$set$lifetime(rocket, 3);
        rocket.onUpdate();
        assertEquals(0.04D, EntityFireworkRocket.mcc$get$motionY(rocket), 1.0E-6D);
        rocket.onUpdate();
        rocket.onUpdate();
        assertFalse(EntityFireworkRocket.mcc$get$isDead(rocket));
        rocket.onUpdate();
        assertTrue(EntityFireworkRocket.mcc$get$isDead(rocket), "dead at once; it leaves the world at the end of the tick, as in 1.12.2");
    }

    @Test
    void anAnvilHurtsWhatItFallsOn() throws ReflectiveOperationException {
        var falling = Allocated.of(EntityFallingBlock.class);
        assertFalse(EntityFallingBlock.mcc$get$hurtEntities(falling));
        Allocated.of(Carried1122.Weight.class).falls(falling);
        assertTrue(EntityFallingBlock.mcc$get$hurtEntities(falling));
    }
}
