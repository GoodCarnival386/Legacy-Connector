package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityEvokerFangs;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's own evoker fangs bite and go, as the class they extend did in 1.12.2. */
class OwnFangs1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    public static class Jaws extends EntityEvokerFangs {
        boolean gone;

        public Jaws(World world) {
            super(world);
        }

        @Override
        public void setDead() {
            gone = true;
        }
    }

    public static class Bitten extends EntityCreature {
        List<Float> hits;

        public Bitten(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            if (hits != null && source.isMagicDamage()) hits.add(amount);
            return true;
        }
    }

    @Test
    void theyBiteOnceInTheEighthTickAndAreGoneInTheTwentyThird() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData().withServer();
        var jaws = HostedMob1122.thing(Jaws.class, level);
        var bitten = HostedMob1122.in(Bitten.class, level);
        bitten.hits = new ArrayList<>();
        jaws.setPosition(0.5D, 0.0D, 0.5D);
        bitten.setPosition(0.5D, 0.0D, 0.5D);
        int bite = 0, end = 0;
        for (int tick = 1; tick <= 40 && end == 0; tick++) {
            jaws.onUpdate();
            if (bite == 0 && !bitten.hits.isEmpty()) bite = tick;
            if (jaws.gone) end = tick;
        }
        assertEquals(List.of(6.0F), bitten.hits);
        assertEquals(8, bite);
        assertEquals(23, end);
    }
}
