package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** Calls 1.14 dropped, answered as 1.13.2 did ({@link Calls1132}). */
class Calls1132Test {
    @BeforeAll
    static void game() throws Exception {
        GameForTests.living();
    }

    private static final AABB BOX = new AABB(5.0, 0.0, 0.0, 6.0, 2.0, 1.0);

    @Test
    void anOpenFieldShowsTheWholeBoxAndAWallNothing() throws Exception {
        Vec3 blast = new Vec3(0.5, 1.0, 0.5);
        assertEquals(1.0F, Asked1132.blockDensity(BlocksLevel.of(Map.of()), blast, BOX));
        Map<BlockPos, BlockState> wall = new HashMap<>();
        for (int y = -2; y < 5; y++) for (int z = -3; z < 5; z++) wall.put(new BlockPos(3, y, z), Blocks.STONE.defaultBlockState());
        assertEquals(0.0F, Asked1132.blockDensity(BlocksLevel.of(wall), blast, BOX));
    }

    @Test
    void aLowWallHidesAPart() throws Exception {
        Map<BlockPos, BlockState> wall = new HashMap<>();
        for (int z = -3; z < 5; z++) wall.put(new BlockPos(3, 0, z), Blocks.STONE.defaultBlockState());
        float share = Asked1132.blockDensity(BlocksLevel.of(wall), new Vec3(0.5, 0.5, 0.5), BOX);
        assertTrue(share > 0.0F && share < 1.0F, "share " + share);
    }

    private static LootItemCondition of(boolean answer) {
        return new LootItemCondition() {
            @Override
            public LootItemConditionType getType() {
                return null;
            }

            @Override
            public boolean test(LootContext context) {
                return answer;
            }
        };
    }

    @Test
    void conditionsMustAllHoldAndNoneIsAYes() {
        LootItemCondition always = of(true);
        assertTrue(Calls1132.testConditions(null, new Random(), null));
        assertTrue(Calls1132.testConditions(new LootItemCondition[] {always}, new Random(), null));
        assertFalse(Calls1132.testConditions(new LootItemCondition[] {always, of(false)}, new Random(), null));
    }

    @Test
    void sleepWentWellIsNoProblem() {
        assertNull(Sleep1132.ok());
    }

    @Test
    void aPlateSeenFromTheFrontTurnsItsPitchOver() {
        assertEquals(-30.0F, Calls1132.facingPitch(30.0F, true));
        assertEquals(30.0F, Calls1132.facingPitch(30.0F, false));
    }

    @Test
    void aThrownPotionHoldsItsBottle() throws Exception {
        BlocksLevel level = BlocksLevel.of(Map.of());
        var thrower = new net.minecraft.world.entity.animal.Cow(net.minecraft.world.entity.EntityType.COW, level);
        assertTrue(Calls1132.potion(level, thrower, new ItemStack(Items.LINGERING_POTION)).getItem().is(Items.LINGERING_POTION));
    }

    @Test
    void aFuelSlotTakesCoalAndBucketsOnly() {
        var slot = new FuelSlot1132(new net.minecraft.world.SimpleContainer(1), 0, 0, 0);
        assertTrue(slot.mayPlace(new ItemStack(Items.BUCKET)));
        assertFalse(slot.mayPlace(new ItemStack(Items.STONE)));
        assertEquals(1, slot.getMaxStackSize(new ItemStack(Items.BUCKET)));
    }

    /** The super call of a mod's onInitialSpawn knows the place and the reason the game named, and a mod's own call neither. */
    @Test
    void aSpawningMobKeepsItsLevelAndReason() throws Exception {
        BlocksLevel own = BlocksLevel.of(Map.of());
        var mob = new net.minecraft.world.entity.animal.Cow(net.minecraft.world.entity.EntityType.COW, own);
        var named = new net.minecraft.world.DifficultyInstance(net.minecraft.world.Difficulty.HARD, 0L, 0L, 0.0F);
        BlocksLevel region = BlocksLevel.of(Map.of());
        assertSame(named, Entity1132.spawning(region, named, net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION));
        assertEquals(net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION, Entity1132.spawnReason(mob, named));
        var another = new net.minecraft.world.DifficultyInstance(net.minecraft.world.Difficulty.HARD, 0L, 0L, 0.0F);
        assertEquals(net.minecraft.world.entity.MobSpawnType.MOB_SUMMONED, Entity1132.spawnReason(mob, another));
        if (region instanceof net.minecraft.world.level.ServerLevelAccessor) assertSame(region, Entity1132.spawnLevel(mob, named));
    }

    @Test
    void aRecipeThatDoesNotSayIsACraftingRecipe() {
        assertSame(net.minecraft.world.item.crafting.RecipeType.CRAFTING, Recipes1132.type(new Object()));
    }

    @Test
    void aWornSwordCanBeRepairedAndAStoneNot() {
        assertTrue(Asked1132.isRepairable(Items.IRON_SWORD));
        assertFalse(Asked1132.isRepairable(Items.STONE));
    }
}
