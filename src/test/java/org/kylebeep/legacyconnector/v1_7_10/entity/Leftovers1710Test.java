package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntitySheep;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipe;
import legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipeList;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.OwnBody1710;
import testmod1710.Remembering1710;

/** Small members of 1.7.10 the layer did not have. */
class Leftovers1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @Test
    void aMobLandsWithItsOwnSound() throws ReflectiveOperationException {
        var own = HostedMob1710.host(HostedMob1710.of(Remembering1710.class)).getFallSounds();
        assertEquals(SoundEvents.EMPTY, own.small(), "a mod's null is silence");
        assertEquals(SoundEvents.GENERIC_EXPLODE.value(), own.big());
        var plain = HostedMob1710.host(HostedMob1710.of(OwnBody1710.class)).getFallSounds();
        assertEquals(SoundEvents.GENERIC_SMALL_FALL, plain.small());
        assertEquals(SoundEvents.GENERIC_BIG_FALL, plain.big());
    }

    @Test
    void aMobFromTheSaveIsTold() throws ReflectiveOperationException {
        var mob = HostedMob1710.of(Remembering1710.class);
        var host = HostedMob1710.host(mob);
        LegacyHosts.readWithItsChunk(new EntityJoinLevelEvent(host, host.level(), false));
        assertEquals(0, mob.read, "a new one is not");
        LegacyHosts.readWithItsChunk(new EntityJoinLevelEvent(host, host.level(), true));
        assertEquals(1, mob.read);
    }

    private static MerchantRecipe trade(int emeralds, int second) {
        return new MerchantRecipe(new ItemStack(Items.emerald, emeralds), second == 0 ? null : new ItemStack(Items.apple, second), new ItemStack(Items.bread));
    }

    @Test
    void theSameTradeForLess() {
        assertTrue(trade(3, 0).hasSameItemsAs(trade(5, 0)));
        assertFalse(trade(5, 0).hasSameItemsAs(trade(5, 0)), "equal is not less");
        assertFalse(trade(5, 0).hasSameItemsAs(trade(3, 0)));
        assertTrue(trade(5, 1).hasSameItemsAs(trade(3, 2)), "less of one of the two is enough");
        assertFalse(trade(3, 1).hasSameItemsAs(trade(5, 0)), "another trade");
    }

    @Test
    void theCheaperOfferTakesThePlace() {
        var list = new MerchantRecipeList();
        var first = trade(5, 0);
        list.addToListWithCheck(first);
        list.addToListWithCheck(trade(7, 0));
        assertEquals(List.of(first), list);
        var other = trade(5, 2);
        list.addToListWithCheck(other);
        var cheap = trade(3, 0);
        list.addToListWithCheck(cheap);
        assertEquals(List.of(cheap, other), list);
    }

    @Test
    void aUsedUpOfferIsStillTheOneThatMatches() {
        var list = new MerchantRecipeList();
        var used = trade(3, 0);
        used.func_82785_h();
        list.add(used);
        list.add(trade(2, 0));
        assertSame(used, list.canRecipeBeUsed(new ItemStack(Items.emerald, 9), null, 0));
    }

    @Test
    void tradesTravelInTheOldForm() {
        var list = new MerchantRecipeList();
        var used = trade(3, 2);
        used.func_82785_h();
        list.add(used);
        list.add(trade(4, 0));
        var buf = new PacketBuffer(io.netty.buffer.Unpooled.buffer());
        list.func_151391_a(buf);
        var back = MerchantRecipeList.func_151390_b(buf);
        assertEquals(0, buf.readableBytes());
        assertTrue(((MerchantRecipe) back.get(0)).isRecipeDisabled());
        assertFalse(((MerchantRecipe) back.get(1)).isRecipeDisabled());
    }

    @Test
    void theRestAnswers() {
        assertEquals(EntitySheep.getRandomSheepColor(new Random(5L)), EntitySheep.getRandomFleeceColor(new Random(5L)));
        assertTrue(new ItemStack(Items.bread).canEditBlocks());
        List<Object> found = new ArrayList<>();
        new EmptyChunk(null, 0, 0).getEntitiesWithinAABBForEntity(null, null, found, null);
        assertEquals(List.of(), found);
    }
}
