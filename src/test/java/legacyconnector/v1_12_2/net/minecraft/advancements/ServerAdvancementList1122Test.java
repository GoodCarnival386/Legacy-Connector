package legacyconnector.v1_12_2.net.minecraft.advancements;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.advancements.critereon.AbstractCriterionInstance;
import legacyconnector.v1_12_2.net.minecraft.server.FakeRunningServer1122;
import legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;

/** What mods do to 1.12.2's static advancement list by reflection happens to the running server's advancements. */
class ServerAdvancementList1122Test {
    private FakeRunningServer1122 running;
    private ServerAdvancementManager game;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static net.minecraft.resources.ResourceLocation name(String id) {
        return net.minecraft.resources.ResourceLocation.parse(id);
    }

    private static AdvancementHolder holder(String id, String parent) {
        return new AdvancementHolder(name(id), new net.minecraft.advancements.Advancement(Optional.ofNullable(parent).map(ServerAdvancementList1122Test::name),
                Optional.empty(), net.minecraft.advancements.AdvancementRewards.EMPTY, Map.of(), new AdvancementRequirements(List.of()), false));
    }

    @BeforeEach
    void start() throws ReflectiveOperationException {
        running = new FakeRunningServer1122();
        running.set("registries", RegistryLayer.createRegistryAccess());
        game = new ServerAdvancementManager(RegistryAccess.EMPTY);
        load(holder("minecraft:story/root", null), holder("minecraft:story/mine_stone", "minecraft:story/root"),
                holder("minecraft:story/upgrade_tools", "minecraft:story/mine_stone"), holder("somepack:extra", "minecraft:story/root"));
        var levels = new LinkedHashMap<Object, Object>();
        levels.put(Level.OVERWORLD, BlocksLevel.of(Map.of()));
        running.set("levels", levels);
    }

    /** The game's own load of its data packs, into a manager of its own. */
    private void load(AdvancementHolder... all) throws ReflectiveOperationException {
        var byId = new LinkedHashMap<net.minecraft.resources.ResourceLocation, AdvancementHolder>();
        for (var one : all) byId.put(one.id(), one);
        Allocated.set(game, ServerAdvancementManager.class, "advancements", byId);
        game.tree().addAll(byId.values());
        var managers = Allocated.of(ReloadableServerResources.class);
        Allocated.set(managers, ReloadableServerResources.class, "advancements", game);
        var type = Class.forName("net.minecraft.server.MinecraftServer$ReloadableResources");
        var made = type.getDeclaredConstructors()[0];
        made.setAccessible(true);
        running.set("resources", made.newInstance(null, managers));
    }

    @AfterEach
    void stop() throws ReflectiveOperationException {
        running.close();
    }

    /** As mods reach it. */
    private static AdvancementList list() throws ReflectiveOperationException {
        var field = AdvancementManager.class.getDeclaredField("ADVANCEMENT_LIST");
        field.setAccessible(true);
        return (AdvancementList) field.get(null);
    }

    private static Advancement.Builder builder(String parent) {
        Map<String, Criterion> criteria = new HashMap<>();
        criteria.put("never", new Criterion(new AbstractCriterionInstance(new ResourceLocation("impossible"))));
        return new Advancement.Builder(parent == null ? null : new ResourceLocation(parent), null, AdvancementRewards.EMPTY, criteria, new String[][] {{"never"}});
    }

    private static int count(AdvancementManager manager) {
        int n = 0;
        for (Advancement ignored : manager.getAdvancements()) n++;
        return n;
    }

    @Test
    void whatAModLoadsIsTheGames() throws Exception {
        Map<ResourceLocation, Advancement.Builder> more = new LinkedHashMap<>();
        more.put(new ResourceLocation("own:child"), builder("own:first"));
        more.put(new ResourceLocation("own:first"), builder("minecraft:story/root"));
        more.put(new ResourceLocation("own:lost"), builder("own:nowhere"));
        list().loadAdvancements(more);

        assertEquals(Set.of(new ResourceLocation("own:lost")), more.keySet(), "only the one without its parent is left");
        assertEquals(6, count(AdvancementManager.INSTANCE));
        assertEquals("minecraft:story/root", AdvancementManager.INSTANCE.getAdvancement(new ResourceLocation("own:first")).getParent().getId().toString());
        AdvancementHolder known = game.get(name("own:child"));
        assertNotNull(known, "the game finds it by its name");
        assertEquals(Set.of("never"), known.value().criteria().keySet());
        assertNull(game.get(name("own:lost")));
        assertEquals("own:first", game.tree().get(known).parent().holder().id().toString());
    }

    @Test
    void whatAModTakesOutGoesWithItsChildren() throws Exception {
        list().removeAll(Set.of(new ResourceLocation("minecraft:story/mine_stone")));
        assertNull(game.get(name("minecraft:story/mine_stone")));
        assertNull(game.get(name("minecraft:story/upgrade_tools")));
        assertNotNull(game.get(name("minecraft:story/root")));
        assertEquals(2, count(AdvancementManager.INSTANCE));
    }

    @Test
    void aReloadBringsBackWhatTheDataPacksGave() throws Exception {
        Map<ResourceLocation, Advancement.Builder> more = new HashMap<>();
        more.put(new ResourceLocation("own:first"), builder(null));
        list().loadAdvancements(more);
        list().removeAll(Set.of(new ResourceLocation("minecraft:story/root")));
        assertEquals(1, count(AdvancementManager.INSTANCE));
        AdvancementManager.INSTANCE.reload();
        assertEquals(4, count(AdvancementManager.INSTANCE));
        assertEquals(4, game.getAllAdvancements().size());
        assertNull(game.get(name("own:first")));
        assertNotNull(game.get(name("somepack:extra")));
        assertFalse(AdvancementManager.INSTANCE.hasErrored());
    }

    /** The mod that empties the list, collects the built-in ones into its map and loads that. */
    @Test
    void theBuiltInOnesCanBeCollected() throws Exception {
        var builtIn = AdvancementManager.class.getDeclaredMethod("loadBuiltInAdvancements", Map.class);
        builtIn.setAccessible(true);
        Map<ResourceLocation, Advancement.Builder> all = new HashMap<>();
        Advancement.Builder own = builder(null);
        all.put(new ResourceLocation("minecraft:story/root"), own);
        list().clear();
        assertEquals(0, game.getAllAdvancements().size());
        builtIn.invoke(AdvancementManager.INSTANCE, all);
        assertEquals(3, all.size());
        assertSame(own, all.get(new ResourceLocation("minecraft:story/root")), "one that is there already is kept");
        list().loadAdvancements(all);
        assertEquals(3, game.getAllAdvancements().size());
        assertEquals(Set.of("never"), game.get(name("minecraft:story/root")).value().criteria().keySet());
    }

    private static class Own extends AdvancementManager {
        static int reloads;

        Own() {
            super(null);
        }

        @Override
        public void reload() {
            super.reload();
            reloads++;
            Map<ResourceLocation, Advancement.Builder> more = new HashMap<>();
            more.put(new ResourceLocation("own:by_manager"), builder("minecraft:story/root"));
            try {
                list().loadAdvancements(more);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }
    }

    @Test
    void aModsManagerInTheWorldIsTheServers() throws Exception {
        Own.reloads = 0;
        Own own = new Own();
        assertEquals(1, Own.reloads, "the constructor loads");
        World world = WorldBridge1122.wrap(running.server.overworld());
        var field = World.class.getDeclaredField("advancementManager");
        field.setAccessible(true);
        assertSame(AdvancementManager.INSTANCE, new MinecraftServer().getAdvancementManager());
        field.set(world, own);
        try {
            assertSame(own, new MinecraftServer().getAdvancementManager());
            assertEquals(5, count(own));

            // /reload: the game made itself a new manager, and 1.12.2 asked the server's to load again
            game = new ServerAdvancementManager(RegistryAccess.EMPTY);
            load(holder("minecraft:story/root", null));
            assertEquals(1, count(own));
            org.kylebeep.legacyconnector.v1_12_2.advancement.ServerAdvancements1122.reloaded(running.server);
            assertEquals(2, Own.reloads);
            assertTrue(game.get(name("own:by_manager")) != null);
        } finally {
            field.set(world, AdvancementManager.INSTANCE);
        }
    }

    @Test
    void withoutAServerNothingIsThere() throws Exception {
        running.close();
        AdvancementManager.INSTANCE.reload();
        list().removeAll(Set.of(new ResourceLocation("minecraft:story/root")));
        assertEquals(0, count(AdvancementManager.INSTANCE));
        assertNull(AdvancementManager.INSTANCE.getAdvancement(new ResourceLocation("minecraft:story/root")));
        assertEquals(4, game.getAllAdvancements().size());
    }
}
