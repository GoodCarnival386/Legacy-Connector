package legacyconnector.v1_12_2.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.PrimedTnt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2's move ends in resetPositionToBB: a box that a mod set is where the entity goes on. */
class BoxMovesEntity1122Test {
    private PrimedTnt modern;

    @BeforeAll
    static void game() {
        GameForTests.entities();
    }

    @BeforeEach
    void stand() throws ReflectiveOperationException {
        modern = new PrimedTnt(EntityType.TNT, BlocksLevel.of(Map.of()));
        modern.noPhysics = true;
        modern.setPos(0.5, 64, 0.5);
    }

    @Test
    void theNextMoveStartsAtTheBox() {
        var view = new Entity(modern) {};
        view.setEntityBoundingBox(view.getEntityBoundingBox().offset(0, 1, 0));
        view.move(MoverType.SELF, 0.25, 0, 0);
        assertEquals(65, modern.getY(), 1e-9);
        assertEquals(0.75, modern.getX(), 1e-9);
        view.move(MoverType.SELF, 0.25, 0, 0);
        assertEquals(65, modern.getY(), 1e-9);
    }

    @Test
    void theSizeItHasAlreadyLeavesTheBox() {
        var view = new Entity(modern) {};
        view.setEntityBoundingBox(view.getEntityBoundingBox().expand(0, 1, 0));
        double top = modern.getBoundingBox().maxY;
        view.setSize(modern.getBbWidth(), modern.getBbHeight());
        assertEquals(top, modern.getBoundingBox().maxY, 1e-9);
        assertEquals(64.0 + modern.getBbHeight() + 1, top, 1e-6);
    }
}
