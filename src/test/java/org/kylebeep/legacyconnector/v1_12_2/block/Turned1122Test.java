package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122PlainBlock;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;
import testmod1122.Turned1122;

/** A wrench on a mod's pillar, rail and chest, and the rail that power switches, as Forge 1.12.2 and the game had them. */
class Turned1122Test {
    private static final BlockPos AT = new BlockPos(3, 70, -5);
    private static final legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos OLD = legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.mcc$of(AT);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        legacyconnector.v1_12_2.net.minecraft.init.Blocks.STONE.getDefaultState(); // Blocks is there, as in a game, before a state is read
        if (BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static BlockState hosted(Block legacy, int meta) {
        var modern = new Legacy1122PlainBlock(legacy, BlockBehaviour.Properties.of());
        legacy.mcc$modern = modern;
        return modern.defaultBlockState().setValue(Legacy1122Block.META, meta);
    }

    private static World world(Map<BlockPos, BlockState> blocks) throws ReflectiveOperationException {
        return WorldBridge1122.wrap(BlocksLevel.of(blocks).withServer().writable());
    }

    @Test
    void aPillarTakesTheNextAxis() throws ReflectiveOperationException {
        var pillar = new Turned1122.Pillar();
        var world = world(Map.of(AT, hosted(pillar, 0)));
        assertTrue(pillar.rotateBlock(world, OLD, EnumFacing.UP));
        int once = pillar.getMetaFromState(world.getBlockState(OLD));
        assertTrue(pillar.rotateBlock(world, OLD, EnumFacing.UP));
        int twice = pillar.getMetaFromState(world.getBlockState(OLD));
        assertTrue(pillar.rotateBlock(world, OLD, EnumFacing.UP));
        assertEquals(java.util.Set.of(4, 8), java.util.Set.of(once, twice));
        assertEquals(0, pillar.getMetaFromState(world.getBlockState(OLD)), "round again");
    }

    @Test
    void aRailTakesTheNextShape() throws ReflectiveOperationException {
        var rail = new Turned1122.Rail();
        var world = world(Map.of(AT, hosted(rail, 0)));
        assertTrue(rail.rotateBlock(world, OLD, EnumFacing.UP));
        assertEquals(1, rail.getMetaFromState(world.getBlockState(OLD)));
    }

    @Test
    void powerSwitchesARailWithThreeNeighbours() throws ReflectiveOperationException {
        var rail = new Turned1122.Rail();
        var state = hosted(rail, 0);
        var power = new Turned1122.Power();
        var blocks = new HashMap<BlockPos, BlockState>(Map.of(AT, state, AT.east(), state, AT.south(), state));
        var two = world(blocks);
        rail.hears(two.getBlockState(OLD), two, OLD, power);
        assertEquals(0, rail.getMetaFromState(two.getBlockState(OLD)), "no switch");

        blocks.put(AT.west(), state);
        var three = world(blocks);
        rail.hears(three.getBlockState(OLD), three, OLD, rail);
        assertEquals(0, rail.getMetaFromState(three.getBlockState(OLD)), "another rail is no power");
        rail.hears(three.getBlockState(OLD), three, OLD, power);
        assertEquals(6, rail.getMetaFromState(three.getBlockState(OLD)), "south to east while nothing powers it");
    }

    @Test
    void magmaBoilsTheWaterAboveIt() throws ReflectiveOperationException {
        var ember = new Turned1122.Ember();
        var world = world(Map.of(AT, hosted(ember, 0), AT.above(), net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(),
                AT.above(2), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()));
        ember.updateTick(world, OLD, world.getBlockState(OLD), new java.util.Random(1));
        assertTrue(world.isAirBlock(OLD.up()));
        world.setBlockState(OLD.up(), legacyconnector.v1_12_2.net.minecraft.init.Blocks.STONE.getDefaultState());
        ember.updateTick(world, OLD, world.getBlockState(OLD), new java.util.Random(1));
        assertFalse(world.isAirBlock(OLD.up()), "water alone");
    }

    private static String spawns(java.util.List<legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.SpawnListEntry> list) {
        var out = new java.util.ArrayList<String>();
        for (var e : list) out.add(e.entityClass.getSimpleName() + " " + e.itemWeight + " " + e.minGroupCount + "-" + e.maxGroupCount);
        return String.join(", ", out);
    }

    @Test
    void aModsGlacierHasTheSnowyBiomesAnimals() {
        var glacier = new Turned1122.Glacier(false);
        assertEquals("EntityRabbit 10 2-3, EntityPolarBear 1 1-2", spawns(glacier.getSpawnableList(legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType.CREATURE)));
        String monsters = spawns(glacier.getSpawnableList(legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType.MONSTER));
        assertTrue(monsters.endsWith("EntitySkeleton 20 4-4, EntityStray 80 4-4"), monsters);
        assertFalse(monsters.contains("EntitySkeleton 100"), monsters);
        assertEquals(0.07F, glacier.getSpawningChance());
        assertEquals(legacyconnector.v1_12_2.net.minecraft.init.Blocks.SNOW, new Turned1122.Glacier(true).topBlock.getBlock());
        assertTrue(glacier.getRandomTreeFeature(new java.util.Random(1)) instanceof legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenTaiga2);
    }

    @Test
    void aModsSavannaHasHorsesAndGrass() {
        var low = new Turned1122.Steppe(0.1F);
        String animals = spawns(low.getSpawnableList(legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType.CREATURE));
        assertTrue(animals.endsWith("EntityHorse 1 2-6, EntityDonkey 1 1-1"), animals);
        assertTrue(spawns(new Turned1122.Steppe(1.2F).getSpawnableList(legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType.CREATURE)).endsWith("EntityLlama 8 4-4"));
        assertEquals(1, low.decorator.treesPerChunk);
        assertEquals(20, low.decorator.grassPerChunk);
    }

    @Test
    void aPistonHeadIsAPlateWithAnArm() throws ReflectiveOperationException {
        var head = new Turned1122.Head();
        var world = world(Map.of(AT, hosted(head, 1)));
        var state = world.getBlockState(OLD);
        var box = state.getBoundingBox(world, OLD);
        assertEquals(0.75D, box.minY);
        assertEquals(1.0D, box.maxY);
        var boxes = new java.util.ArrayList<legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB>();
        head.addCollisionBoxToList(state, world, OLD, new legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB(0, 60, -10, 10, 80, 0), boxes, null, false);
        assertEquals(2, boxes.size());
        assertEquals(69.75D, boxes.get(1).minY, "a quarter into the piston");
        assertEquals(70.75D, boxes.get(1).maxY);
        assertEquals(3.375D, boxes.get(1).minX);
    }

    @Test
    void aWrenchLeavesAnExtendedPiston() throws ReflectiveOperationException {
        var piston = new Turned1122.Piston();
        var world = world(Map.of(AT, hosted(piston, 2)));
        assertTrue(piston.causesSuffocation(world.getBlockState(OLD)));
        assertTrue(piston.rotateBlock(world, OLD, EnumFacing.UP));
        int turned = piston.getMetaFromState(world.getBlockState(OLD));
        assertTrue(turned != 2);
        world.setBlockState(OLD, piston.getStateFromMeta(turned | 8));
        assertFalse(piston.causesSuffocation(world.getBlockState(OLD)));
        assertFalse(piston.rotateBlock(world, OLD, EnumFacing.UP));
        assertEquals(turned | 8, piston.getMetaFromState(world.getBlockState(OLD)));
    }

    @Test
    void aChestBesideAnotherStays() throws ReflectiveOperationException {
        var chest = new Turned1122.Chest();
        var state = hosted(chest, 2);
        var alone = world(Map.of(AT, state));
        assertTrue(chest.rotateBlock(alone, OLD, EnumFacing.UP));
        assertEquals(5, chest.getMetaFromState(alone.getBlockState(OLD)), "north to east");
        var pair = world(Map.of(AT, state, AT.east(), state));
        assertFalse(chest.rotateBlock(pair, OLD, EnumFacing.UP));
        assertEquals(2, chest.getMetaFromState(pair.getBlockState(OLD)));
    }
}
