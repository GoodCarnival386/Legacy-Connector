package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.effect.EntityLightningBolt;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's own kind of lightning bolt runs 1.12.2's update: it strikes what is near while it shines, asks Forge first, and is over after a few flashes. */
class OwnLightning1122Test {
    public static class Harmless extends EntityLightningBolt {
        public int updates;

        public Harmless(World world) {
            super(world, 0.5D, 64.0D, 0.5D, true);
        }

        protected Harmless(World world, boolean effectOnly) {
            super(world, 0.5D, 64.0D, 0.5D, effectOnly);
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            updates++;
        }
    }

    public static class Harmful extends Harmless {
        public Harmful(World world) {
            super(world, false);
        }
    }

    public static class Struck extends EntityLightningBolt {
        public int times;

        public Struck(World world) {
            super(world, 1.5D, 64.0D, 0.5D, true);
        }

        @Override
        public void onStruckByLightning(EntityLightningBolt bolt) {
            times++;
        }
    }

    public static class Guard {
        public Entity spared;

        @SubscribeEvent
        public void onStruck(EntityStruckByLightningEvent event) {
            if (event.getEntity() == spared) event.setCanceled(true);
        }
    }

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.living();
    }

    private static int strikes(Class<? extends Harmless> kind, boolean spared) throws ReflectiveOperationException {
        BlocksLevel level = BlocksLevel.of(Map.of()).withWorldData().withServer();
        Struck near = HostedMob1122.thing(Struck.class, level);
        Harmless bolt = HostedMob1122.thing(kind, level);
        var guard = new Guard();
        if (spared) guard.spared = near;
        MinecraftForge.EVENT_BUS.register(guard);
        try {
            for (int n = 0; n < 60 && !Entity.mcc$get$isDead(bolt); n++) bolt.onUpdate();
        } finally {
            MinecraftForge.EVENT_BUS.unregister(guard);
        }
        assertTrue(Entity.mcc$get$isDead(bolt), "over after its flashes: " + bolt.updates);
        return near.times;
    }

    @Test
    void itStrikesWhatIsNear() throws ReflectiveOperationException {
        assertTrue(strikes(Harmful.class, false) > 0);
        assertEquals(0, strikes(Harmful.class, true), "a handler spared it");
        assertEquals(0, strikes(Harmless.class, false), "only an effect");
    }
}
