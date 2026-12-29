package org.kylebeep.legacyconnector.core.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MixinTargetCompat;

/** Old end portals had no cooldown: an entity an old mod held back is asked again in the next tick. */
class EndPortalAsksTest {
    private static final int WAIT = 300;
    private ArmorStand stand;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @BeforeEach
    void inThePortal() throws ReflectiveOperationException {
        stand = new ArmorStand(EntityType.ARMOR_STAND, BlocksLevel.of(Map.of()));
        stand.setPortalCooldown(WAIT);
    }

    private int waitAfter(Object portal, Supplier<Entity> move) {
        EndPortalAsks.journey(portal, stand, move);
        return stand.getPortalCooldown();
    }

    @Test
    void anOldHandlerThatKeepsTheEntityIsAskedAgain() {
        var transition = new DimensionTransition(null, Vec3.ZERO, Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING);
        assertEquals(0, waitAfter(Blocks.END_PORTAL, () -> {
            MixinTargetCompat.destinationLevel(transition);
            return stand;
        }));
    }

    @Test
    void anOldListenerThatRefusesIsAskedAgain() {
        assertEquals(0, waitAfter(Blocks.END_PORTAL, () -> {
            legacyconnector.v1_20_1.ForgeApi1201.eventSetCanceled(new EntityTravelToDimensionEvent(stand, Level.END), true);
            return null;
        }));
    }

    @Test
    void whatNoOldModRefusedKeepsTheCooldown() {
        assertEquals(WAIT, waitAfter(Blocks.END_PORTAL, () -> null));
        assertEquals(WAIT, waitAfter(Blocks.END_PORTAL, () -> {
            new EntityTravelToDimensionEvent(stand, Level.END).setCanceled(true);
            return null;
        }));
    }

    @Test
    void aNetherPortalKeepsItsCooldown() {
        assertEquals(WAIT, waitAfter(Blocks.NETHER_PORTAL, () -> {
            EndPortalAsks.oldModAsked();
            return null;
        }));
        assertEquals(WAIT, waitAfter(null, () -> {
            EndPortalAsks.oldModAsked();
            return null;
        }));
    }

    @Test
    void whoTravelledKeepsTheCooldown() {
        assertEquals(WAIT, waitAfter(Blocks.END_PORTAL, () -> {
            EndPortalAsks.oldModAsked();
            stand.setRemoved(Entity.RemovalReason.CHANGED_DIMENSION);
            return null;
        }));
    }

    @Test
    void anotherEntitysRefusalDoesNotCountAndTheAnswerIsHandedOn() throws ReflectiveOperationException {
        var other = new ArmorStand(EntityType.ARMOR_STAND, BlocksLevel.of(Map.of()));
        assertEquals(WAIT, waitAfter(Blocks.END_PORTAL, () -> {
            EndPortalAsks.oldModRefused(other);
            return null;
        }));
        assertSame(other, EndPortalAsks.journey(Blocks.END_PORTAL, stand, () -> other));
        EndPortalAsks.oldModAsked(); // no journey under way: nothing happens
        assertEquals(WAIT, stand.getPortalCooldown());
    }
}
