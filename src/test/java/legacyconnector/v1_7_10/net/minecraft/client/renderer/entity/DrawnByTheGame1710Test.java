package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityBoat;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityTNTPrimed;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** What the game's renderer is told when a mod has an old entity drawn: turned and placed as the game's, not in 1.7.10's numbers. */
class DrawnByTheGame1710Test {
    private static World world;

    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        GameForTests.entities();
        world = World.mcc$wrap(BlocksLevel.of(Map.of()).withWorldData().withServer());
    }

    /** Yaw and height the game draws with, for an entity drawn at y 5 turned by 30. */
    private static String drawn(Entity entity) {
        var out = new String[1];
        var before = RenderModernEntity.games;
        RenderModernEntity.games = (modern, x, y, z, yaw, partialTicks, pose) -> out[0] = yaw + " " + Math.round(y * 1000.0D);
        RenderContext.beginWorld(new com.mojang.blaze3d.vertex.PoseStack(), type -> null, 0, 0);
        try {
            RenderModernEntity.INSTANCE.doRender(entity, 1.0D, 5.0D, 2.0D, 30.0F, 1.0F);
        } finally {
            RenderContext.end();
            RenderModernEntity.games = before;
        }
        return out[0];
    }

    /** The bow: a quarter turn. */
    @Test
    void aBoatIsTurned() {
        assertEquals("120.0", drawn(new EntityBoat(world)).split(" ")[0]);
        assertEquals("30.0", drawn(new EntityTNTPrimed(world)).split(" ")[0]);
    }

    /** 1.7.10 drew boat and TNT around their middle, the game draws from the bottom; a mob is drawn from its feet in both. */
    @Test
    void theyAreDrawnFromTheBottom() {
        assertEquals("4700", drawn(new EntityBoat(world)).split(" ")[1]);
        assertEquals("4510", drawn(new EntityTNTPrimed(world)).split(" ")[1]);
    }
}
