package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Without a 1.12.2 handler the game's own answers stand, and nothing else is asked. */
class CollisionQuestions1122Test {
    private static final AABB BOX = new AABB(0, 0, 0, 1, 1, 1);

    @BeforeAll
    static void boot() {
        GameForTests.entities();
    }

    @Test
    void nobodyListens() {
        var entity = new Marker(EntityType.MARKER, null); // has no level: any other question would fail
        List<VoxelShape> own = List.of(Shapes.block());
        assertSame(own, CollisionBoxes1122.collisions(entity, BOX, () -> own));
        assertTrue(CollisionBoxes1122.noCollision(entity, BOX, () -> true));
        assertFalse(CollisionBoxes1122.noCollision(entity, BOX, () -> false));
    }
}
