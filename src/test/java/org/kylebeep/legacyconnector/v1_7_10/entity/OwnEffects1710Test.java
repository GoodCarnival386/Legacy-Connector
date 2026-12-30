package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What a mod takes out of the effects it is handed leaves the mob; the callbacks for an effect change the attributes when a mod calls them itself. */
class OwnEffects1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.living();
    }

    public static class Mob extends EntityLiving {
        public Mob(World world) {
            super(world);
        }

        void begin(PotionEffect effect) {
            onNewPotionEffect(effect);
        }

        void change(PotionEffect effect, boolean reapply) {
            onChangedPotionEffect(effect, reapply);
        }

        void end(PotionEffect effect) {
            onFinishedPotionEffect(effect);
        }

        double speed() {
            return getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue();
        }
    }

    private static PotionEffect speed(int amplifier) {
        return new PotionEffect(legacyconnector.v1_7_10.net.minecraft.potion.Potion.moveSpeed.id, 200, amplifier);
    }

    private static Mob mob() throws ReflectiveOperationException {
        Mob mob = HostedMob1710.of(Mob.class);
        mob.addPotionEffect(speed(0));
        assertEquals(1, mob.getActivePotionEffects().size());
        return mob;
    }

    @Test
    void takenOutOfTheCollection() throws ReflectiveOperationException {
        Mob mob = mob();
        mob.getActivePotionEffects().clear();
        assertFalse(mob.isPotionActive(legacyconnector.v1_7_10.net.minecraft.potion.Potion.moveSpeed));

        mob = mob();
        for (var each = mob.getActivePotionEffects().iterator(); each.hasNext();) {
            each.next();
            each.remove();
        }
        assertFalse(mob.isPotionActive(legacyconnector.v1_7_10.net.minecraft.potion.Potion.moveSpeed));
    }

    @Test
    void takenOutOfTheMapAndPutBack() throws ReflectiveOperationException {
        Mob mob = mob();
        @SuppressWarnings("unchecked")
        java.util.HashMap<Object, Object> map = legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase.mcc$get$activePotionsMap(mob);
        assertNotNull(map.remove(legacyconnector.v1_7_10.net.minecraft.potion.Potion.moveSpeed.id));
        assertFalse(mob.isPotionActive(legacyconnector.v1_7_10.net.minecraft.potion.Potion.moveSpeed));
        map.put(legacyconnector.v1_7_10.net.minecraft.potion.Potion.moveSpeed.id, speed(1));
        assertTrue(mob.isPotionActive(legacyconnector.v1_7_10.net.minecraft.potion.Potion.moveSpeed));
    }

    @Test
    void theCallbacksOfAModsOwnCall() throws ReflectiveOperationException {
        Mob mob = HostedMob1710.of(Mob.class);
        double plain = mob.speed();
        assertTrue(plain > 0);
        mob.begin(speed(0));
        double faster = mob.speed();
        assertTrue(faster > plain);
        mob.change(speed(1), false);
        assertEquals(faster, mob.speed());
        mob.change(speed(1), true);
        assertTrue(mob.speed() > faster);
        mob.end(speed(1));
        assertEquals(plain, mob.speed());
    }

    @Test
    void theGamesOwnCallChangesNothingTwice() throws ReflectiveOperationException {
        Mob mob = HostedMob1710.of(Mob.class);
        double plain = mob.speed();
        mob.mcc$onNewPotionEffect(speed(0));
        assertEquals(plain, mob.speed());
        mob.mcc$onFinishedPotionEffect(speed(0));
        assertEquals(plain, mob.speed());
    }
}
