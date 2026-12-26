package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityBoat;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityEnderCrystal;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityFallingBlock;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItemFrame;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityTippedArrow;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's own things built on the game's that change nothing themselves. */
public final class Things1122 {
    private Things1122() {}

    public static class Boat extends EntityBoat { public Boat(World world) { super(world); } }
    public static class Crystal extends EntityEnderCrystal { public Crystal(World world) { super(world); } }
    public static class Falling extends EntityFallingBlock { public Falling(World world) { super(world); } }
    public static class Frame extends EntityItemFrame { public Frame(World world) { super(world); } }
    public static class Arrow extends EntityTippedArrow { public Arrow(World world) { super(world); } }
}
