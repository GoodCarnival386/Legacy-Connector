package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** {@link LegacyEnchantmentViews}: the stand-in class of a vanilla entry, the 1.20.1 rarity of a weight, and how a mixed class is recognised. */
class LegacyEnchantmentViewsTest {
    @Test
    void vanillaEntriesGetTheirOldClass() {
        assertInstanceOf(LegacyDamageEnchantment.class, LegacyEnchantmentViews.create(ResourceLocation.withDefaultNamespace("smite")));
        assertEquals(1, ((LegacyDamageEnchantment) LegacyEnchantmentViews.create(ResourceLocation.withDefaultNamespace("smite"))).type);
        assertInstanceOf(LegacyArrowPiercingEnchantment.class, LegacyEnchantmentViews.create(ResourceLocation.withDefaultNamespace("piercing")));
        assertInstanceOf(LegacyProtectionEnchantment.class, LegacyEnchantmentViews.create(ResourceLocation.withDefaultNamespace("feather_falling")));
        assertNull(LegacyEnchantmentViews.create(ResourceLocation.withDefaultNamespace("density")));
        assertNull(LegacyEnchantmentViews.create(ResourceLocation.fromNamespaceAndPath("somemod", "sharpness")));
    }

    @Test
    void weightsAreRarities() {
        assertEquals(LegacyEnchantment.Rarity.COMMON, LegacyEnchantmentViews.rarityOf(10));
        assertEquals(LegacyEnchantment.Rarity.UNCOMMON, LegacyEnchantmentViews.rarityOf(5));
        assertEquals(LegacyEnchantment.Rarity.RARE, LegacyEnchantmentViews.rarityOf(2));
        assertEquals(LegacyEnchantment.Rarity.VERY_RARE, LegacyEnchantmentViews.rarityOf(1));
    }

    @Test
    void mixinHandlerNames() {
        assertTrue(LegacyEnchantmentViews.handlerName("handler$zza000$mod$canApply"));
        assertTrue(LegacyEnchantmentViews.handlerName("modifyReturnValue$zzb000$mod$canApply"));
        assertFalse(LegacyEnchantmentViews.handlerName("lambda$canEnchant$0"));
        assertFalse(LegacyEnchantmentViews.handlerName("canEnchant"));
        assertFalse(LegacyEnchantmentViews.mixed(LegacyDamageEnchantment.class)); // no mixin in a unit test
    }
}
