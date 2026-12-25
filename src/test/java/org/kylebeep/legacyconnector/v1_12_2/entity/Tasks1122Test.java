package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIEatGrass;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAILeapAtTarget;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITempt;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIWander;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.GoalTask1122;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Tasked1122;

/** The AI tasks act as often and last as long as 1.12.2's (values read from its bytecode): modern goals count on being asked every other tick. */
class Tasks1122Test {
    private Tasked1122 mob;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void aMob() throws ReflectiveOperationException {
        mob = HostedMob1122.in(Tasked1122.class, BlocksLevel.of(Map.of()).withWorldData());
        mob.setLocationAndAngles(0.5, 64.0, 0.5, 0.0F, 0.0F);
        mob.dice.clear();
    }

    private static Object goal(GoalTask1122 task) throws ReflectiveOperationException {
        var m = GoalTask1122.class.getDeclaredMethod("mcc$goal");
        m.setAccessible(true);
        return m.invoke(task);
    }

    private static Object field(Class<?> owner, Object of, String name) throws ReflectiveOperationException {
        var f = owner.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(of);
    }

    @Test
    void itWandersAsOftenAsItSays() throws ReflectiveOperationException {
        // the goal halves its number
        var wander = new EntityAIWander(mob, 1.0D);
        assertEquals(240, field(RandomStrollGoal.class, goal(wander), "interval"));
        wander.setExecutionChance(50);
        assertEquals(100, field(RandomStrollGoal.class, goal(wander), "interval"));
        assertEquals(240, field(RandomStrollGoal.class, goal(new EntityAIWanderAvoidWater(mob, 1.0D)), "interval"));
    }

    @Test
    void anUpdateSkipsTheDice() throws ReflectiveOperationException {
        var wander = new EntityAIWander(mob, 1.0D);
        assertEquals(false, field(RandomStrollGoal.class, goal(wander), "forceTrigger"));
        wander.makeUpdate();
        assertEquals(true, field(RandomStrollGoal.class, goal(wander), "forceTrigger"));
    }

    @Test
    void itLeapsOneTimeInFive() throws ReflectiveOperationException {
        var other = HostedMob1122.of(Tasked1122.class);
        other.setLocationAndAngles(3.5, 64.0, 0.5, 0.0F, 0.0F);
        mob.target = other;
        var ground = net.minecraft.world.entity.Entity.class.getDeclaredField("onGround"); // the level has no chunks to look below
        ground.setAccessible(true);
        ground.setBoolean(mob.mcc$entity, true);
        var leap = new EntityAILeapAtTarget(mob, 0.4F);
        assertTrue(leap.shouldExecute());
        assertEquals(List.of(5), mob.dice);
        leap.startExecuting();
        assertEquals(0.4, Entity.mcc$get$motionX(mob), 1.0E-6);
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
    void aTemptedMobLosesInterestForAHundredTurns() throws ReflectiveOperationException {
        var tempt = new EntityAITempt(mob, 1.0D, Items.WHEAT, false);
        tempt.resetTask();
        assertEquals(100, field(TemptGoal.class, goal(tempt), "calmDown"));
    }
}
