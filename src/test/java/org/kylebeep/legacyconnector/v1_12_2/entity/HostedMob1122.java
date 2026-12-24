package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/** A 1.12.2 mod's mob with the host it has in the game, for tests. */
final class HostedMob1122 extends MobHost1122 {
    @SuppressWarnings({"unchecked", "rawtypes"})
    private HostedMob1122(Level level) {
        super((EntityType) EntityType.ZOMBIE, level, null);
    }

    static <T extends Entity> T of(Class<T> type) throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of());
        var host = new HostedMob1122(level);
        var legacy = Hosts1122.construct(type, host, level);
        assertNotNull(legacy, "constructed");
        Allocated.set(host, MobHost1122.class, "legacy", legacy);
        EntityBridge1122.bind(legacy, host);
        assertTrue(legacy.mcc$hosted());
        return type.cast(legacy);
    }

    static HostedMob1122 host(Entity mob) {
        return (HostedMob1122) mob.mcc$entity;
    }
}
