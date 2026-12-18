package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.storage.loot.providers.number.BinomialDistributionGenerator;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Round 10 (net / chunk / server / data): RewindableStream and the collision statics, boss bar packets, 1.16 loot number JSON. */
class NetData1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void rewindableStreamReplaysAndReadsLazily() {
        int[] pulled = {0};
        RewindableStream1165<Integer> s = new RewindableStream1165<>(Stream.of(1, 2, 3).peek(i -> pulled[0]++));
        assertEquals(1, s.getStream().findFirst().orElseThrow());
        assertEquals(1, pulled[0], "read lazily");
        assertEquals(List.of(1, 2, 3), s.getStream().toList());
        assertEquals(List.of(1, 2, 3), s.getStream().toList(), "replayed from the cache");
        assertEquals(3, pulled[0]);
    }

    @Test
    void collideBoundingBoxClipsByTheShapes() {
        VoxelShape floor = Shapes.create(new AABB(-5, -1, -5, 5, 0, 5));
        VoxelShape wall = Shapes.create(new AABB(1, 0, -5, 2, 5, 5));
        AABB box = new AABB(0, 0, 0, 0.5, 1, 0.5);
        Vec3 moved = RewindableStream1165.collideBoundingBoxLegacy(new Vec3(2, -1, 0), box, new RewindableStream1165<>(Stream.of(floor, wall)));
        assertEquals(0.0, moved.y, 1e-9, "the floor stops the fall");
        assertEquals(0.5, moved.x, 1e-9, "the wall stops the box at x = 1");
        assertEquals(0.0, moved.z, 1e-9);
    }

    @Test
    void bossPacketsPerOperationAndTheirValues() {
        ServerBossEvent event = new ServerBossEvent(Component.literal("Boss"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        event.setProgress(0.25F);
        event.setDarkenScreen(true);
        var add = BossEvent1165.packet(BossEvent1165.Operation.ADD, event);
        assertEquals(event.getId(), BossEvent1165.id(add));
        assertEquals("Boss", BossEvent1165.name(add).getString());
        assertEquals(0.25F, BossEvent1165.progress(add));
        assertEquals(BossEvent.BossBarColor.RED, BossEvent1165.color(add));
        assertEquals(BossEvent.BossBarOverlay.NOTCHED_10, BossEvent1165.overlay(add));
        assertTrue(BossEvent1165.darkenScreen(add));
        for (BossEvent1165.Operation op : BossEvent1165.Operation.values()) {
            assertEquals(event.getId(), BossEvent1165.id(BossEvent1165.packet(op, event)), op.name());
        }
        assertEquals(List.of("ADD", "REMOVE", "UPDATE_PCT", "UPDATE_NAME", "UPDATE_STYLE", "UPDATE_PROPERTIES"),
                Stream.of(BossEvent1165.Operation.values()).map(Enum::name).toList(), "1.16's order (mods switch on the ordinal)");
    }

    @Test
    void lootNumbersRead116Json() {
        assertInstanceOf(ConstantValue.class, NumberProviders1165.deserialize(JsonParser.parseString("3"), null));
        var uniform = NumberProviders1165.deserialize(JsonParser.parseString("{\"min\": 1, \"max\": 4}"), null);
        assertInstanceOf(UniformGenerator.class, uniform, "1.16's untyped range is uniform");
        assertInstanceOf(BinomialDistributionGenerator.class,
                NumberProviders1165.deserialize(JsonParser.parseString("{\"type\": \"minecraft:binomial\", \"n\": 3, \"p\": 0.5}"), null));
        var json = NumberProviders1165.serialize(uniform, null);
        assertEquals("minecraft:uniform", json.getAsJsonObject().get("type").getAsString());
        assertInstanceOf(UniformGenerator.class, NumberProviders1165.deserialize(json, null), "round trip");
    }
}
