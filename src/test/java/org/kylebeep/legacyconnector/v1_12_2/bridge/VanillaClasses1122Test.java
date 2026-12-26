package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockAir;
import legacyconnector.v1_12_2.net.minecraft.block.BlockCommandBlock;
import legacyconnector.v1_12_2.net.minecraft.block.BlockGlazedTerracotta;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.flatten.VanillaFlattening;

/** The game's own blocks are instances of the classes 1.12.2's Block.registerBlocks made them of: mods ask {@code getBlock() instanceof BlockAir}. */
class VanillaClasses1122Test {
    /** Read from 1.12.2's registration. */
    private static final String[] CLASSES = {
            "BlockAir: AIR",
            "BlockAnvil: ANVIL",
            "BlockBarrier: BARRIER",
            "BlockBrewingStand: BREWING_STAND",
            "BlockButtonStone: STONE_BUTTON",
            "BlockButtonWood: WOODEN_BUTTON",
            "BlockCarpet: CARPET",
            "BlockChorusFlower: CHORUS_FLOWER",
            "BlockChorusPlant: CHORUS_PLANT",
            "BlockCommandBlock: CHAIN_COMMAND_BLOCK COMMAND_BLOCK REPEATING_COMMAND_BLOCK",
            "BlockDragonEgg: DRAGON_EGG",
            "BlockEmptyDrops: BEDROCK",
            "BlockEndGateway: END_GATEWAY",
            "BlockFence: ACACIA_FENCE BIRCH_FENCE DARK_OAK_FENCE JUNGLE_FENCE NETHER_BRICK_FENCE OAK_FENCE SPRUCE_FENCE",
            "BlockFenceGate: ACACIA_FENCE_GATE BIRCH_FENCE_GATE DARK_OAK_FENCE_GATE JUNGLE_FENCE_GATE OAK_FENCE_GATE SPRUCE_FENCE_GATE",
            "BlockGlass: GLASS",
            "BlockHardenedClay: HARDENED_CLAY",
            "BlockHay: HAY_BLOCK",
            "BlockLadder: LADDER",
            "BlockLever: LEVER",
            "BlockMelon: MELON_BLOCK",
            "BlockNetherBrick: NETHER_BRICK RED_NETHER_BRICK",
            "BlockNetherrack: NETHERRACK",
            "BlockOre: COAL_ORE DIAMOND_ORE EMERALD_ORE GOLD_ORE IRON_ORE LAPIS_ORE QUARTZ_ORE",
            "BlockPane: GLASS_PANE IRON_BARS",
            "BlockPressurePlate: STONE_PRESSURE_PLATE WOODEN_PRESSURE_PLATE",
            "BlockPressurePlateWeighted: HEAVY_WEIGHTED_PRESSURE_PLATE LIGHT_WEIGHTED_PRESSURE_PLATE",
            "BlockRedstoneOre: LIT_REDSTONE_ORE REDSTONE_ORE",
            "BlockRedstoneTorch: REDSTONE_TORCH UNLIT_REDSTONE_TORCH",
            "BlockRotatedPillar: PURPUR_PILLAR",
            "BlockSeaLantern: SEA_LANTERN",
            "BlockSlime: SLIME_BLOCK",
            "BlockSnowBlock: SNOW",
            "BlockSoulSand: SOUL_SAND",
            "BlockStandingSign: STANDING_SIGN",
            "BlockStructure: STRUCTURE_BLOCK",
            "BlockStructureVoid: STRUCTURE_VOID",
            "BlockTNT: TNT",
            "BlockTorch: TORCH",
            "BlockTripWire: TRIPWIRE",
            "BlockVine: VINE",
            "BlockWall: COBBLESTONE_WALL",
            "BlockWallSign: WALL_SIGN",
            "BlockWeb: WEB",
            "BlockWorkbench: CRAFTING_TABLE"
    };

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Map<String, String> classes() {
        Map<String, String> out = new LinkedHashMap<>();
        for (String row : CLASSES) for (String field : row.substring(row.indexOf(':') + 2).split(" ")) out.put(field, row.substring(0, row.indexOf(':')));
        for (String color : "WHITE ORANGE MAGENTA LIGHT_BLUE YELLOW LIME PINK GRAY SILVER CYAN PURPLE BLUE BROWN GREEN RED BLACK".split(" ")) {
            out.put(color + "_GLAZED_TERRACOTTA", "BlockGlazedTerracotta");
        }
        return out;
    }

    private static Block block(String field) throws ReflectiveOperationException {
        return (Block) Blocks.class.getField(field).get(null);
    }

    @Test
    void eachBlockIsOfItsOwnClass() throws ReflectiveOperationException {
        List<String> wrong = new ArrayList<>();
        for (var e : classes().entrySet()) {
            Class<?> made = block(e.getKey()).getClass();
            if (made.isAnonymousClass()) made = made.getSuperclass(); // 1.12.2's constructor is protected there
            if (!made.getSimpleName().equals(e.getValue())) wrong.add(e.getKey() + " is a " + made.getSimpleName());
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void anEmptyPlaceIsABlockAir() throws ReflectiveOperationException {
        assertInstanceOf(BlockAir.class, Blocks.AIR);
        var level = BlocksLevel.of(Map.of(new net.minecraft.core.BlockPos(0, 64, 0), net.minecraft.world.level.block.Blocks.OAK_FENCE.defaultBlockState())).withServer();
        var world = WorldBridge1122.wrap(level);
        assertInstanceOf(BlockAir.class, world.getBlockState(new BlockPos(0, 65, 0)).getBlock());
        assertSame(Blocks.AIR, world.getBlockState(new BlockPos(0, 65, 0)).getBlock());
        assertSame(Blocks.OAK_FENCE, world.getBlockState(new BlockPos(0, 64, 0)).getBlock());
    }

    /** What the class says of a metadata and what the world stores for it are the same block and state as before. */
    @Test
    void everyMetadataTheGameSavedKeepsItsState() throws ReflectiveOperationException {
        List<String> wrong = new ArrayList<>();
        for (String field : classes().keySet()) {
            Block block = block(field);
            String path = block.getRegistryName().getPath();
            int id = VanillaFlattening.blockId(path);
            if (id < 0) wrong.add(field + ": no number for " + path);
            var row = VanillaTable1122.block(path);
            for (int meta = 0; meta < 16 && id >= 0; meta++) {
                if (row != null && row.canonical(meta) != meta) continue;
                var legacy = block.getStateFromMeta(meta);
                int back = block.getMetaFromState(legacy);
                if (back != meta) wrong.add(field + ":" + meta + " reads back as " + back);
                var expected = VanillaFlattening.state(id, meta);
                var modern = StatesBridge1122.toModern(legacy);
                if (modern != expected) wrong.add(field + ":" + meta + " is " + modern + ", not " + expected);
                else if (StatesBridge1122.toLegacy(modern).getBlock() != block) wrong.add(field + ":" + meta + " comes back as " + StatesBridge1122.toLegacy(modern));
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void theirStatesHaveThePropertiesModsAskFor() {
        assertEquals(EnumFacing.UP, Blocks.COMMAND_BLOCK.getStateFromMeta(9).getValue(BlockCommandBlock.FACING));
        assertTrue(Blocks.COMMAND_BLOCK.getStateFromMeta(9).getValue(BlockCommandBlock.CONDITIONAL));
        assertEquals(EnumFacing.WEST, Blocks.RED_GLAZED_TERRACOTTA.getStateFromMeta(1).getValue(BlockGlazedTerracotta.FACING));
    }
}
