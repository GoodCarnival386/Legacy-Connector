package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.EntityDamageSource;
import org.junit.jupiter.api.Test;
import testmod1122.HookDamage;

/** A mod's damage source that names deaths itself is asked for the message; the shim's own sources keep the modern one. */
class DeathMessages1122Test {
    @Test void aModSourceThatOverridesGetDeathMessageNamesTheDeath() {
        assertTrue(DamageSource.mcc$ownsDeathMessage(HookDamage.OwnWords.class));
        assertTrue(DamageSource.mcc$ownsDeathMessage(HookDamage.InheritedWords.class));
    }

    @Test void sourcesWithoutTheirOwnWordsKeepTheModernMessage() {
        assertFalse(DamageSource.mcc$ownsDeathMessage(HookDamage.TypeOnly.class));
        assertFalse(DamageSource.mcc$ownsDeathMessage(EntityDamageSource.class));
        assertFalse(DamageSource.mcc$ownsDeathMessage(DamageSource.class));
    }

    private static void says(String key, String arguments, legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent message) {
        var text = (legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation) message;
        org.junit.jupiter.api.Assertions.assertEquals(key, text.getKey());
        org.junit.jupiter.api.Assertions.assertEquals(arguments, java.util.Arrays.stream(text.getFormatArgs())
                .map(a -> ((legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent) a).getUnformattedText()).toList().toString());
    }

    /** "sting" is a type 1.12.2 did not have, with all three texts in the language file. */
    @Test void aTypeOfAModSaysItsOwnText() throws ReflectiveOperationException {
        org.kylebeep.legacyconnector.GameForTests.entities();
        var ann = testmod1122.Shapes1122.Fighter.make("Ann");
        var bob = testmod1122.Shapes1122.Fighter.make("Bob");
        assertTrue(new DamageSource("sting").mcc$namesDeath());
        assertFalse(new DamageSource("fall").mcc$namesDeath());
        says("death.attack.sting", "[Ann]", new DamageSource("sting").getDeathMessage(ann));
        ann.foe = bob;
        says("death.attack.sting.player", "[Ann, Bob]", new DamageSource("sting").getDeathMessage(ann));
        says("death.attack.unwritten", "[Ann]", new DamageSource("unwritten").getDeathMessage(ann));
        says("death.attack.sting", "[Ann, Bob]", new EntityDamageSource("sting", bob).getDeathMessage(ann));
        bob.held = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.STICK);
        says("death.attack.sting", "[Ann, Bob]", new EntityDamageSource("sting", bob).getDeathMessage(ann));
        bob.held.setStackDisplayName("Pin");
        var named = (legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation) new EntityDamageSource("sting", bob).getDeathMessage(ann);
        org.junit.jupiter.api.Assertions.assertEquals("death.attack.sting.item", named.getKey());
        org.junit.jupiter.api.Assertions.assertEquals(3, named.getFormatArgs().length);
        // shot by Bob: his hand counts; shot by nobody: the shot is named
        var indirect = new legacyconnector.v1_12_2.net.minecraft.util.EntityDamageSourceIndirect("sting", ann, bob);
        org.junit.jupiter.api.Assertions.assertEquals("death.attack.sting.item",
                ((legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation) indirect.getDeathMessage(ann)).getKey());
        says("death.attack.sting", "[Ann, Ann]", new legacyconnector.v1_12_2.net.minecraft.util.EntityDamageSourceIndirect("sting", ann, null).getDeathMessage(ann));
    }
}
