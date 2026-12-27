package legacyconnector.v1_7_10.net.minecraftforge.common.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.world.WorldServer;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_7_10.net.minecraftforge.event.entity.EntityEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.LegacyFakePlayers;

/** A stand-in player a mod constructs announces itself as every entity did: mods attach their player data there. */
class StandInPlayers1710Test {
    public static final class Listener {
        final List<Object> seen = new ArrayList<>();

        @SubscribeEvent
        public void on(EntityEvent.EntityConstructing e) {
            seen.add(e.entity);
        }
    }

    private final Listener listener = new Listener();
    private final GameProfile profile = new GameProfile(new UUID(7, 7), "Digger");
    private BlocksLevel level;

    @BeforeEach
    void levelWithItsStandIn() throws Exception {
        GameForTests.boot();
        level = BlocksLevel.of(Map.of()).withWorldData().withServer();
        var modern = Allocated.of(net.neoforged.neoforge.common.util.FakePlayer.class);
        Allocated.set(modern, net.minecraft.world.entity.Entity.class, "level", level);
        Allocated.set(modern, net.minecraft.world.entity.player.Player.class, "inventory", new net.minecraft.world.entity.player.Inventory(modern));
        Allocated.set(modern, net.minecraft.world.entity.player.Player.class, "foodData", new net.minecraft.world.food.FoodData());
        Allocated.set(modern, net.minecraft.server.level.ServerPlayer.class, "server", level.getServer());
        players().put(level, new HashMap<>(Map.of(profile, modern)));
        MinecraftForge.EVENT_BUS.register(listener);
    }

    @AfterEach
    void forget() throws Exception {
        MinecraftForge.EVENT_BUS.unregister(listener);
        players().remove(level);
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> players() throws ReflectiveOperationException {
        var field = LegacyFakePlayers.class.getDeclaredField("PLAYERS");
        field.setAccessible(true);
        return (Map<Object, Object>) field.get(null);
    }

    @Test
    void aFakePlayer() {
        var made = new FakePlayer((WorldServer) legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level), profile);
        assertEquals(1, listener.seen.size());
        assertSame(made, listener.seen.get(0));
    }

    @Test
    void aServerPlayer() {
        var made = new EntityPlayerMP(null, (WorldServer) legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level), profile, null);
        assertEquals(1, listener.seen.size());
        assertSame(made, listener.seen.get(0));
    }

    @Test
    void aModsOwnPlayerClass() {
        var made = new Actor((WorldServer) legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level), profile);
        assertEquals(1, listener.seen.size());
        assertSame(made, listener.seen.get(0));
    }

    private static final class Actor extends EntityPlayer {
        Actor(WorldServer world, GameProfile profile) {
            super(world, profile);
        }

        @Override
        public void addChatMessage(legacyconnector.v1_7_10.net.minecraft.util.IChatComponent text) {}

        @Override
        public boolean canCommandSenderUseCommand(int level, String command) {
            return false;
        }

        @Override
        public legacyconnector.v1_7_10.net.minecraft.util.ChunkCoordinates getPlayerCoordinates() {
            return null;
        }
    }
}
