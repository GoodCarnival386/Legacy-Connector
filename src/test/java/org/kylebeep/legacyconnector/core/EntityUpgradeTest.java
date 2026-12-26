package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.mojang.datafixers.DSL;
import com.mojang.serialization.Dynamic;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

class EntityUpgradeTest {
    private static final String STAND = "{id:\"minecraft:armor_stand\",HandItems:[{id:\"minecraft:diamond\",Count:1b,tag:{mark:5}},{}]}";
    private static final String CART = "{id:\"some:cart\",Items:[{Slot:0b,id:\"minecraft:diamond\",Count:2b,tag:{mark:6}}]}";

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static CompoundTag tag(String text) {
        try {
            return TagParser.parseTag(text);
        } catch (Exception e) {
            throw new IllegalArgumentException(text, e);
        }
    }

    private static CompoundTag game(DSL.TypeReference type, CompoundTag tag, int from, int to) {
        return (CompoundTag) DataFixers.getDataFixer().update(type, new Dynamic<>(NbtOps.INSTANCE, tag), from, to).getValue();
    }

    private static CompoundTag apart(EntityUpgrade.Kind kind, DSL.TypeReference type, CompoundTag root, int from) {
        return EntityUpgrade.apart(kind, root, upgrades(type, from));
    }

    private static EntityUpgrade.Game upgrades(DSL.TypeReference type, int from) {
        return new EntityUpgrade.Game(rest -> game(type, rest, from, 3955), one -> {
            if (one.getBoolean("boom")) throw new IllegalStateException("boom");
            return game(References.ENTITY, one, from, 3955);
        }, one -> game(References.ITEM_STACK, one, from, 3955), id -> !id.startsWith("gone:"), id -> id.startsWith("some:"));
    }

    private static CompoundTag entityFile(String entities, int from) {
        return apart(EntityUpgrade.Kind.ENTITY_CHUNK, References.ENTITY_CHUNK,
                tag("{DataVersion:" + from + ",Position:[I;0,0],Entities:[" + entities + "]}"), from);
    }

    @Test
    void anEntityThatCannotBeUpgradedIsKeptAndTheRestGoesOn() {
        CompoundTag out = entityFile("{id:\"some:bad\",boom:1b,Pos:[1.0d,2.0d,3.0d]}," + STAND, 3465);
        CompoundTag kept = out.getList("Entities", 10).getCompound(0);
        assertEquals("minecraft:marker", kept.getString("id"));
        assertEquals("some:bad", kept.getCompound("NeoForgeData").getCompound(EntityUpgrade.FAILED_KEY).getString("id"));
        assertEquals(5, mark(out.getList("Entities", 10).getCompound(1).getList("HandItems", 10).getCompound(0)));
    }

    /** What a 1.15.2 (and 1.16.5) mod creature saves from the vanilla classes it extends. */
    @Test
    void anOwnerAndVanillaFieldsOfAModsCreatureAreUpgraded() {
        String item = "{id:\"minecraft:diamond\",Count:1b,tag:{mark:9}}";
        CompoundTag out = entityFile("{id:\"some:pet\",OwnerUUID:\"0f4a7c1e-1111-2222-3333-444455556666\",SaddleItem:" + item + ",ArmorItem:" + item
                + ",Items:[{Slot:2b,id:\"minecraft:diamond\",Count:1b,tag:{mark:9}}],Offers:{Recipes:[{buy:" + item + ",sell:" + item
                + "}]},Inventory:[" + item + "]}", 2230).getList("Entities", 10).getCompound(0);
        assertEquals("some:pet", out.getString("id"));
        assertEquals(new java.util.UUID(0x0f4a7c1e11112222L, 0x3333444455556666L), out.getUUID("Owner"));
        assertEquals(9, mark(out.getCompound("SaddleItem")));
        assertEquals(9, mark(out.contains("body_armor_item") ? out.getCompound("body_armor_item") : out.getCompound("ArmorItem")), out.toString());
        assertEquals(9, mark(out.getList("Items", 10).getCompound(0)));
        assertEquals(2, out.getList("Items", 10).getCompound(0).getByte("Slot"));
        CompoundTag recipe = out.getCompound("Offers").getList("Recipes", 10).getCompound(0);
        assertEquals(9, mark(recipe.getCompound("sell")), out.toString());
        assertEquals(9, mark(out.getList("Inventory", 10).getCompound(0)));
    }

    @Test
    void theZombieStandInChangesNothingElseOfAModsCreature() {
        String creature = "{id:\"some:beast\",Health:7.5f,Age:-100,InLove:0,Pos:[1.0d,2.0d,3.0d],Motion:[0.0d,0.0d,0.0d],Rotation:[1.0f,2.0f],"
                + "Attributes:[{Name:\"generic.maxHealth\",Base:30.0d}],Sitting:1b,CustomName:'{\"text\":\"a\"}',Variant:3,IsBaby:0b,Color:2,"
                + "own:{deep:[1,2]},ForgeData:{a:1},PersistenceRequired:1b}";
        for (int from : new int[] {1976, 2230, 2586, 3465}) {
            CompoundTag before = tag(creature);
            CompoundTag after = entityFile(creature, from).getList("Entities", 10).getCompound(0);
            java.util.Set<String> added = new java.util.TreeSet<>(after.getAllKeys());
            added.removeAll(before.getAllKeys());
            java.util.Set<String> gone = new java.util.TreeSet<>(before.getAllKeys());
            gone.removeAll(after.getAllKeys());
            System.out.println("CONVERTED from " + from + " added " + added + " gone " + gone + " | " + after.get("Attributes") + " | " + after.get("attributes"));
            assertEquals(java.util.Set.of(), java.util.Set.copyOf(entityFile("{id:\"some:beast\",own:1b}", from).getList("Entities", 10).getCompound(0).getAllKeys().stream().filter(k -> !k.equals("id") && !k.equals("own")).toList()));
            for (String key : before.getAllKeys()) {
                if (key.equals("Attributes") || key.equals("ForgeData")) continue;
                assertEquals(before.get(key), after.get(key), key + " from " + from);
            }
        }
    }

    @Test
    void stacksInAModsOwnFieldsAreUpgradedUnlessItsModReadsTheOldForm() {
        String fields = ",Backpack:{slots:[{id:\"minecraft:diamond\",Count:3b,tag:{mark:4}}]}}";
        CompoundTag out = entityFile("{id:\"native:golem\"" + fields + ",{id:\"some:golem\"" + fields, 3465);
        assertEquals(4, mark(out.getList("Entities", 10).getCompound(0).getCompound("Backpack").getList("slots", 10).getCompound(0)));
        assertEquals(3, out.getList("Entities", 10).getCompound(1).getCompound("Backpack").getList("slots", 10).getCompound(0).getByte("Count"));
    }

    @Test
    void aMissingModsEntityIsKeptAndPutsItsRidersDown() {
        CompoundTag out = apart(EntityUpgrade.Kind.ENTITY_CHUNK, References.ENTITY_CHUNK,
                tag("{DataVersion:3465,Position:[I;0,0],Entities:[{id:\"gone:mount\",Pos:[1.0d,2.0d,3.0d],tamed:1b,Passengers:[" + STAND + "]},"
                        + "{id:\"minecraft:pig\",Passengers:[{id:\"gone:rider\"}]}]}"), 3465);
        assertEquals(List.of("minecraft:armor_stand", "minecraft:marker", "minecraft:marker", "minecraft:pig"),
                out.getList("Entities", 10).stream().map(e -> ((CompoundTag) e).getString("id")).sorted().toList());
        CompoundTag mount = out.getList("Entities", 10).stream().map(CompoundTag.class::cast)
                .map(e -> e.getCompound("NeoForgeData").getCompound(UnreadHosted.ENTITY_KEY)).filter(k -> k.getString("id").equals("gone:mount"))
                .findFirst().orElseThrow();
        assertEquals(1, mount.getByte("tamed"));
    }

    @Test
    void everyOldVersionWithAModsEntity() {
        for (int from : new int[] {1976, 2586}) {
            CompoundTag out = apart(EntityUpgrade.Kind.CHUNK, References.CHUNK,
                    tag("{DataVersion:" + from + ",Level:{xPos:0,zPos:0,Status:\"full\",Sections:[],Entities:[{id:\"some:bear\"}," + STAND + "]}}"), from);
            assertEquals(2, out.getList("entities", 10).size(), "from " + from);
            assertEquals(5, mark(out.getList("entities", 10).getCompound(1).getList("HandItems", 10).getCompound(0)), "from " + from);
        }
        CompoundTag out = apart(EntityUpgrade.Kind.ENTITY_CHUNK, References.ENTITY_CHUNK,
                tag("{DataVersion:2975,Position:[I;0,0],Entities:[{id:\"some:bear\"}," + STAND + "]}"), 2975);
        assertEquals(5, mark(out.getList("Entities", 10).getCompound(1).getList("HandItems", 10).getCompound(0)));
    }

    @Test
    void anEntityFileWithAModsEntityKeepsItemData() {
        CompoundTag out = apart(EntityUpgrade.Kind.ENTITY_CHUNK, References.ENTITY_CHUNK,
                tag("{DataVersion:3465,Position:[I;0,0],Entities:[{id:\"some:bear\",Passengers:[" + STAND + "]}," + CART + "]}"), 3465);
        CompoundTag bear = out.getList("Entities", 10).getCompound(0);
        assertEquals("some:bear", bear.getString("id"));
        assertEquals(5, mark(bear.getList("Passengers", 10).getCompound(0).getList("HandItems", 10).getCompound(0)));
        CompoundTag cart = out.getList("Entities", 10).getCompound(1);
        assertEquals("some:cart", cart.getString("id"));
        assertEquals(6, mark(cart.getList("Items", 10).getCompound(0)));
    }

    @Test
    void anOldChunkKeepsItsEntities() {
        CompoundTag out = apart(EntityUpgrade.Kind.CHUNK, References.CHUNK,
                tag("{DataVersion:2586,Level:{xPos:0,zPos:0,Status:\"full\",Sections:[],Entities:[{id:\"some:bear\"}," + STAND + "]}}"), 2586);
        assertEquals(2, out.getList("entities", 10).size());
        assertEquals(5, mark(out.getList("entities", 10).getCompound(1).getList("HandItems", 10).getCompound(0)));
    }

    @Test
    void theGamesOwnEntitiesAreLeftToTheGame() {
        assertNull(apart(EntityUpgrade.Kind.ENTITY_CHUNK, References.ENTITY_CHUNK, tag("{Entities:[" + STAND + "]}"), 3465));
    }

    @Test
    void modCreaturesInBeehivesAndSpawnersStay() {
        String bee = "{id:\"some:bee\",Health:3.0f}";
        CompoundTag old = apart(EntityUpgrade.Kind.CHUNK, References.CHUNK, tag("{DataVersion:2586,Level:{xPos:0,zPos:0,Status:\"full\",Sections:[],"
                + "TileEntities:[{id:\"minecraft:beehive\",x:1,y:2,z:3,Bees:[{EntityData:" + bee + ",TicksInHive:1,MinOccupationTicks:1}]},"
                + "{id:\"minecraft:mob_spawner\",x:3,y:2,z:3,SpawnData:{id:\"some:bee\"}}]}}"), 2586);
        ListTag tiles = old.getList("block_entities", 10);
        assertEquals("some:bee", tiles.getCompound(0).getList("bees", 10).getCompound(0).getCompound("entity_data").getString("id"), old.toString());
        assertEquals("some:bee", tiles.getCompound(1).getCompound("SpawnData").getCompound("entity").getString("id"), old.toString());
    }

    @Test
    void aPlayersVehicleOfAModKeepsItsItems() {
        CompoundTag out = apart(EntityUpgrade.Kind.PLAYER, References.PLAYER,
                tag("{DataVersion:3465,Inventory:[],RootVehicle:{Attach:[I;1,2,3,4],Entity:" + CART + "}}"), 3465);
        assertEquals(6, mark(out.getCompound("RootVehicle").getCompound("Entity").getList("Items", 10).getCompound(0)));
    }

    private static int mark(CompoundTag stack) {
        return stack.getCompound("components").getCompound("minecraft:custom_data").getInt("mark");
    }
}
