package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;
import legacyconnector.vb1_7_3.net.minecraft.entity.passive.AnimalEntity;
import legacyconnector.vb1_7_3.net.minecraft.world.World;
import org.junit.jupiter.api.Test;

class AnimalsB173Test {
    static class CustomSeat extends AnimalEntity {
        CustomSeat(World world){super(world);}
        @Override public void updatePassengerPosition(){super.updatePassengerPosition();}
        @Override public double getPassengerRidingHeight(){return super.getPassengerRidingHeight()+.5;}
    }
    static class CustomWorld extends AnimalEntity {
        CustomWorld(World world){super(world);}
        @Override public void setWorld(World world){super.setWorld(world);}
    }
    static class TeamSoldier extends AnimalEntity {
        int team;
        TeamSoldier(World world){super(world);}
        @Override public void write(legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound tag){super.write(tag);tag.putShort("Team",(short)team);}
        @Override public void read(legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound tag){super.read(tag);team=tag.getShort("Team");}
    }
    /** Fossil's dinosaurs: they note the size they are drawn with, and heal to a maximum of their own. */
    static class Dinosaur extends AnimalEntity {
        float drawn;
        Dinosaur(World world){super(world);health=150;}
        @Override public void setBoundingBoxSpacing(float width,float height){drawn=height;super.setBoundingBoxSpacing(width,height);}
        @Override public void heal(int amount){health=Math.min(200,health+amount);}
    }
    @Test void aMobThatKeepsItsSizeAndHealsItsOwnWayIsHosted(){
        assertNull(AnimalsB173.unsupportedBehaviour(Dinosaur.class));
        var mob=new Dinosaur(null);mob.setBoundingBoxSpacing(3,4);mob.heal(30);
        assertEquals(4,mob.drawn);assertEquals(3,mob.width);assertEquals(4,mob.height);assertEquals(180,mob.health);
    }
    /** A random source that answers from a list and notes what it was asked. */
    static class Asked extends java.util.Random {
        final java.util.List<Integer> bounds=new java.util.ArrayList<>();final java.util.ArrayDeque<Integer> answers=new java.util.ArrayDeque<>();
        Asked(int... answers){for(int a:answers)this.answers.add(a);}
        @Override public int nextInt(int bound){bounds.add(bound);return answers.remove();}
    }
    static class Walker extends AnimalEntity {
        Walker(World world){super(world);}
        Asked asks(int... answers){var asked=new Asked(answers);random=asked;return asked;}
    }
    /** Beta creature tick: "(path == null && rand(80) == 0) || rand(80) == 0" starts a walk, "path != null && rand(100) != 0" keeps the route. */
    @Test void aStandingMobRollsTwiceForAWalkAndAWalkingOneOnce(){
        var mob=new Walker(null);
        var asked=mob.asks(5,0);assertTrue(mob.mcc$wanderRoll(false));assertEquals(java.util.List.of(80,80),asked.bounds);
        asked=mob.asks(0);assertTrue(mob.mcc$wanderRoll(false));assertEquals(java.util.List.of(80),asked.bounds);
        asked=mob.asks(5,7);assertFalse(mob.mcc$wanderRoll(false));assertEquals(java.util.List.of(80,80),asked.bounds);
        asked=mob.asks(5);assertFalse(mob.mcc$wanderRoll(true));assertEquals(java.util.List.of(80),asked.bounds);
        asked=mob.asks(0);assertTrue(mob.mcc$wanderRoll(true));
        asked=mob.asks(0,1);assertTrue(mob.mcc$givesUpRoute());assertFalse(mob.mcc$givesUpRoute());assertEquals(java.util.List.of(100,100),asked.bounds);
    }
    @Test void saveEnvelopeOverridesAreAdmittedAndRoundTripTheirOwnKeys(){
        assertNull(AnimalsB173.unsupportedBehaviour(TeamSoldier.class));
        var soldier=new TeamSoldier(null);soldier.team=3;soldier.setPosition(1,70,2);
        var tag=new legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound();soldier.write(tag);
        var copy=new TeamSoldier(null);copy.read(tag);
        assertEquals(3,copy.team);assertEquals(1,copy.x,1e-9);
    }
    @Test void originalSeatOverridesAndSuperclassCallsAreAdmitted(){
        assertNull(AnimalsB173.unsupportedBehaviour(CustomSeat.class));
    }
    @Test void unrelatedUnimplementedOverridesStillFailAdmission(){
        assertNotNull(AnimalsB173.unsupportedBehaviour(CustomWorld.class));
    }
}
