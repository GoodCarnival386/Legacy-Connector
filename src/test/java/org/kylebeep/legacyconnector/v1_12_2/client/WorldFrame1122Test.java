package org.kylebeep.legacyconnector.v1_12_2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import legacyconnector.v1_12_2.net.minecraft.client.particle.Particle;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 1.12.2 drew the world from the view entity's interpolated feet, wherever the camera stood. */
class WorldFrame1122Test {
    private static sun.misc.Unsafe unsafe;

    @BeforeAll
    static void game() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.boot();
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        unsafe = (sun.misc.Unsafe) f.get(null);
    }

    /** An entity that went from {@code old} to {@code now} in the last tick. */
    private static Entity walker(Vec3 old, Vec3 now) throws Exception {
        Entity e = (Entity) unsafe.allocateInstance(Marker.class); // no world here
        set(Entity.class, e, "position", now);
        e.xOld = old.x;
        e.yOld = old.y;
        e.zOld = old.z;
        return e;
    }

    private static Camera camera(Entity viewer, Vec3 at, boolean thirdPerson) throws Exception {
        Camera c = new Camera();
        set(Camera.class, c, "entity", viewer);
        set(Camera.class, c, "position", at);
        set(Camera.class, c, "detached", thirdPerson);
        return c;
    }

    private static void set(Class<?> owner, Object target, String field, Object value) throws Exception {
        var f = owner.getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static void near(Vec3 want, Vec3 got) {
        assertEquals(want.x, got.x, 1e-6);
        assertEquals(want.y, got.y, 1e-6);
        assertEquals(want.z, got.z, 1e-6);
    }

    @Test
    void theOriginIsTheFeetInFirstAndThirdPerson() throws Exception {
        Entity viewer = walker(new Vec3(10, 64, -5), new Vec3(11, 65, -5));
        Vec3 feet = new Vec3(10.25, 64.25, -5);
        near(feet, WorldFrame1122.origin(camera(viewer, feet.add(0, 1.62, 0), false), 0.25F));
        near(feet, WorldFrame1122.origin(camera(viewer, feet.add(0, 3.0, 4.0), true), 0.25F));
    }

    @Test
    void withoutAViewEntityTheCameraIsTheOrigin() throws Exception {
        near(new Vec3(1, 2, 3), WorldFrame1122.origin(camera(null, new Vec3(1, 2, 3), false), 1.0F));
    }

    /** What a renderer places by the position it is given and what it places by the viewer's own position lands on the same point of the screen's space. */
    @Test
    void bothWaysToPlaceAThingAgree() throws Exception {
        Vec3 thing = new Vec3(14, 66, -9);
        for (boolean thirdPerson : new boolean[] {false, true}) {
            Entity viewer = walker(new Vec3(10, 64, -5), new Vec3(11, 65, -5));
            Vec3 feet = new Vec3(10.5, 64.5, -5), cam = feet.add(0, thirdPerson ? 2.8 : 1.62, thirdPerson ? 4 : 0);
            Vec3 origin = WorldFrame1122.origin(camera(viewer, cam, thirdPerson), 0.5F);
            WorldFrame1122.tell(null, origin);
            PoseStack pose = new PoseStack();
            WorldFrame1122.toOrigin(pose, origin, cam);
            Vec3 modern = thing.subtract(cam); // where the game itself draws it
            for (Vec3 placed : new Vec3[] {thing.subtract(origin), thing.subtract(feet),
                    thing.subtract(TileEntityRendererDispatcher.staticPlayerX, TileEntityRendererDispatcher.staticPlayerY, TileEntityRendererDispatcher.staticPlayerZ),
                    thing.subtract(Particle.interpPosX, Particle.interpPosY, Particle.interpPosZ)}) {
                Vector3f got = pose.last().pose().transformPosition(placed.toVector3f());
                assertEquals(modern.x, got.x, 1e-4);
                assertEquals(modern.y, got.y, 1e-4);
                assertEquals(modern.z, got.z, 1e-4);
            }
        }
    }
}
