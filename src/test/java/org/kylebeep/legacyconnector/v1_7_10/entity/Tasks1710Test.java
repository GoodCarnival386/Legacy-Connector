package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIAttackOnCollide;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIEatGrass;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAILeapAtTarget;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIPanic;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAITempt;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIWander;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIWatchClosest;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Monsters1710;
import testmod1710.Tasked1710;

/** The AI tasks reach as far, act as often and last as long as 1.7.10's (values read from its bytecode). */
class Tasks1710Test {
    private Tasked1710 mob;
    private Monsters1710.Golem other;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void twoMobs() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData().withDamage();
        mob = HostedMob1710.in(Tasked1710.class, level);
        other = HostedMob1710.in(Monsters1710.Golem.class, level);
        mob.setLocationAndAngles(0.5, 64.0, 0.5, 0.0F, 0.0F);
        other.setLocationAndAngles(3.5, 64.0, 0.5, 0.0F, 0.0F);
        mob.dice.clear();
    }

    /** On the ground without asking the level, which has no chunks, for the block below. */
    private void standing() throws ReflectiveOperationException {
        var ground = net.minecraft.world.entity.Entity.class.getDeclaredField("onGround");
        ground.setAccessible(true);
        ground.setBoolean(mob.mcc$entity, true);
    }

    private static Object field(Object task, String name) throws ReflectiveOperationException {
        var f = task.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(task);
    }

    @Test
    void aWideMobHitsFromAfar() throws ReflectiveOperationException {
        Allocated.set(mob.mcc$entity, net.minecraft.world.entity.Entity.class, "dimensions", EntityDimensions.scalable(2.0F, 2.0F));
        assertEquals(2.0F, Entity.mcc$get$width(mob));
        mob.target = other;
        var task = new EntityAIAttackOnCollide(mob, 1.0D, true);
        double reach = Math.sqrt(16.0 + Entity.mcc$get$width(other));
        other.setPosition(0.5 + reach + 0.1, 64.0, 0.5);
        task.updateTask();
        assertEquals(0, mob.hits);
        other.setPosition(0.5 + reach - 0.1, 64.0, 0.5);
        for (int i = 0; i < 3; ++i) task.updateTask();
        assertEquals(3, mob.hits, "every tick; the target's own hurt time decides what counts");
    }

    @Test
    void itAttacksOnlyTheClassItWasGiven() {
        mob.target = other;
        assertFalse(new EntityAIAttackOnCollide(mob, Monsters1710.Zombie.class, 1.0D, true).shouldExecute());
        assertTrue(mob.dice.isEmpty(), "not even a path is looked for");
        assertFalse(new EntityAIAttackOnCollide(mob, Monsters1710.Golem.class, 1.0D, true).shouldExecute(), "there is no path");
        assertEquals(List.of(7), mob.dice);
    }

    @Test
    void theOldSpeedsAreAbsolute() {
        double own = HostedMob1710.host(mob).getAttributeValue(Attributes.MOVEMENT_SPEED);
        assertTrue(own > 0.0);
        mob.target = other;
        new EntityAIAttackOnCollide((legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving) mob, 0.5F, true).updateTask();
        new EntityAIAttackOnCollide(mob, 0.5D, true).updateTask();
        assertEquals(2, mob.speeds.size());
        assertEquals(0.5 / own, mob.speeds.get(0), 1.0E-6);
        assertEquals(0.5, mob.speeds.get(1));
    }

    @Test
    void theChancesAreTheOldOnes() throws ReflectiveOperationException {
        new EntityAIWander(mob, 1.0D).shouldExecute();
        assertEquals(120, mob.dice.get(0));
        mob.dice.clear();
        mob.target = other;
        standing();
        assertTrue(new EntityAILeapAtTarget(mob, 0.4F).shouldExecute());
        assertEquals(List.of(5), mob.dice);
    }

    @Test
    void aLeapAddsToTheMotion() throws ReflectiveOperationException {
        mob.target = other;
        standing();
        var leap = new EntityAILeapAtTarget(mob, 0.4F);
        assertTrue(leap.shouldExecute());
        mob.setVelocity(0.1, 0.0, 0.0);
        leap.startExecuting();
        assertEquals(0.1 + 0.4 + 0.02, Entity.mcc$get$motionX(mob), 1.0E-6);
        assertEquals(0.4F, Entity.mcc$get$motionY(mob), 1.0E-6);
    }

    @Test
    void grazingTakesFortyTicks() {
        var eat = new EntityAIEatGrass(mob);
        eat.startExecuting();
        assertEquals(40, eat.getEatingGrassTimer());
        eat.updateTask();
        assertEquals(39, eat.getEatingGrassTimer());
    }

    @Test
    void itWatchesForTwoSecondsAtLeast() {
        var watch = new EntityAIWatchClosest(mob, Monsters1710.Golem.class, 8.0F);
        assertTrue(watch.shouldExecute());
        watch.startExecuting();
        int ticks = 0;
        while (watch.continueExecuting() && ticks < 100) {
            watch.updateTask();
            ticks++;
        }
        assertEquals(40, ticks);
    }

    @Test
    void aTemptedMobLosesInterestForAHundredTurns() throws ReflectiveOperationException {
        var tempt = new EntityAITempt(mob, 1.0D, Items.wheat, false);
        tempt.resetTask();
        for (int i = 0; i < 99; ++i) assertFalse(tempt.shouldExecute());
        assertEquals(1, field(tempt, "delayTemptCounter"));
    }

    @Test
    void whoWasHurtByAMobRuns() {
        var panic = new EntityAIPanic(mob, 1.25D);
        assertFalse(panic.shouldExecute());
        mob.attacker = other;
        assertTrue(panic.shouldExecute());
        panic.startExecuting();
        assertEquals(List.of(1.25), mob.speeds);
    }

    /** The modern game wears a raised shield down with every hit, also while its holder cannot be hurt; 1.7.10 had no shields. */
    @Test
    void aRaisedShieldIsHitOnceASecond() throws ReflectiveOperationException {
        var held = net.minecraft.world.entity.LivingEntity.class;
        Allocated.set(other.mcc$entity, held, "useItem", new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD));
        var using = held.getDeclaredMethod("setLivingEntityFlag", int.class, boolean.class);
        using.setAccessible(true);
        using.invoke(other.mcc$entity, 1, true);
        assertTrue(((net.minecraft.world.entity.LivingEntity) other.mcc$entity).isBlocking());
        mob.target = other;
        other.setPosition(1.0, 64.0, 0.5);
        var task = new EntityAIAttackOnCollide(mob, 1.0D, true);
        for (int i = 0; i < 20; ++i) task.updateTask();
        assertEquals(1, mob.hits);
        task.updateTask();
        assertEquals(2, mob.hits);
        using.invoke(other.mcc$entity, 1, false);
        for (int i = 0; i < 3; ++i) task.updateTask();
        assertEquals(5, mob.hits, "without the shield every tick again");
    }
}
