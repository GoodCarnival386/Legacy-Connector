package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** 1.7.10's origin while the client's own player looks: its posY, which held the eye height, wherever the camera stood. */
class LegacyOrigin1710Test {
    private static final Vec3 FEET = new Vec3(10, 64, -5);

    @Test
    void inFirstPersonItIsTheCamera() {
        Vec3 camera = FEET.add(0, 1.62, 0);
        assertSame(camera, RenderEvents1710.clientPlayerOrigin(camera, false, 0.0, FEET, 1.62));
    }

    @Test
    void aModsLiftOfTheViewDoesNotMoveIt() {
        assertEquals(65.62, RenderEvents1710.clientPlayerOrigin(FEET.add(0, 4.62, 0), false, 3.0, FEET, 1.62).y, 1e-9);
    }

    @Test
    void inThirdPersonItStaysAtThePlayersEye() {
        Vec3 origin = RenderEvents1710.clientPlayerOrigin(FEET.add(0, 3, 4), true, 0.0, FEET, 1.62);
        assertEquals(10, origin.x, 1e-9);
        assertEquals(65.62, origin.y, 1e-9);
        assertEquals(-5, origin.z, 1e-9);
    }

    /** A mod's rain in 1.12.2: it subtracts the player's position itself, so what it draws at a place in the world must come out there, seen from the turned camera. */
    @Test
    void aSkyOrWeatherRendererStartsThereToo() {
        Vec3 camera = FEET.add(0, 1.62, 0), thing = new Vec3(14, 70, -9);
        var turned = new org.joml.Matrix4f().rotateX(0.4F).rotateY(1.1F);
        Vector3f got = LegacyDimensionEffects.handlerPose(turned, FEET, camera).last().pose().transformPosition(thing.subtract(FEET).toVector3f());
        Vector3f want = turned.transformPosition(thing.subtract(camera).toVector3f());
        assertEquals(want.x, got.x, 1e-4);
        assertEquals(want.y, got.y, 1e-4);
        assertEquals(want.z, got.z, 1e-4);
    }

    @Test
    void onlyADrawInTheWorldIsToldFromTheOrigin() {
        Vec3 camera = FEET.add(0, 3, 4), origin = FEET.add(0, 1.62, 0), thing = new Vec3(14, 66, -9);
        Vec3 shift = RenderEvents1710.worldShift(thing.subtract(camera), thing, origin, camera);
        assertEquals(0.0, shift.distanceTo(origin.subtract(camera)), 1e-9);
        assertSame(Vec3.ZERO, RenderEvents1710.worldShift(Vec3.ZERO, thing, origin, camera));
    }

    @Test
    void thePoseMovesWithIt() {
        Vec3 camera = FEET.add(0, 3, 4), origin = RenderEvents1710.clientPlayerOrigin(camera, true, 0.0, FEET, 1.62), thing = new Vec3(14, 66, -9);
        PoseStack pose = new PoseStack();
        RenderEvents1710.toOrigin(pose, origin, camera);
        Vector3f got = pose.last().pose().transformPosition(thing.subtract(origin).toVector3f());
        assertEquals(thing.x - camera.x, got.x, 1e-4);
        assertEquals(thing.y - camera.y, got.y, 1e-4);
        assertEquals(thing.z - camera.z, got.z, 1e-4);
    }
}
