package org.kylebeep.legacyconnector.v1_14_4.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge's fluid calls as mods of 1.13.2 to 1.14.3 make them. */
class Fluids1143Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void anEmptyTankAnswersNullAndABooleanDecides() {
        FluidTank1143 tank = new FluidTank1143(1000);
        assertNull(Fluids1143.content(tank));
        assertNull(tank.drain(100, true));
        assertEquals(0, tank.fill((FluidStack) null, true));
        assertEquals(600, tank.fill(new FluidStack(Fluids.WATER, 600), false));
        assertNull(Fluids1143.content(tank), "a simulated fill leaves nothing");
        assertEquals(600, tank.fill(new FluidStack(Fluids.WATER, 600), true));
        assertEquals(200, Fluids1143.drain(tank, 200, true).getAmount());
        assertEquals(400, tank.getFluidAmount());
    }

    @Test
    void aClosedTankTakesNothingButItsOwnMachineDoes() {
        FluidTank1143 tank = new FluidTank1143(1000);
        tank.setCanFill(false);
        FluidStack water = new FluidStack(Fluids.WATER, 300);
        assertEquals(0, tank.fill(water, FluidAction.EXECUTE));
        assertEquals(300, tank.fillInternal(water, true));
        tank.setCanDrain(false);
        assertTrue(tank.drain(100, FluidAction.EXECUTE).isEmpty());
        assertEquals(100, tank.drainInternal(100, true).getAmount());
    }

    @Test
    void tankPropertiesDescribeTheHandler() {
        FluidTank1143 tank = new FluidTank1143(1000);
        TankProperties1143 empty = Fluids1143.tankProperties(tank)[0];
        assertNull(empty.getContents());
        assertEquals(1000, empty.getCapacity());
        tank.fill(new FluidStack(Fluids.LAVA, 50), true);
        TankProperties1143 lava = tank.getTankProperties()[0];
        assertEquals(50, lava.getContents().getAmount());
        assertTrue(lava.canDrainFluidType(new FluidStack(Fluids.LAVA, 1)));
        assertFalse(lava.canDrainFluidType(new FluidStack(Fluids.WATER, 1)));
    }

    /** (The view of a fluid of the game needs NeoForge's fluid type registry, which a unit test does not have.) */
    @Test
    void aFluidOfTheModsOwnIsInNoStack() {
        Fluid1143 own = new Fluid1143("Own", null, null).setDensity(-5).setViscosity(7);
        assertEquals("own", own.getName());
        assertEquals("fluid.Own", own.getUnlocalizedName());
        assertTrue(own.isLighterThanAir());
        assertTrue(Fluids1143.stack(own, 5).isEmpty(), "the game does not know it");
        assertNull(Fluid1143.of(Fluids.EMPTY));
    }
}
