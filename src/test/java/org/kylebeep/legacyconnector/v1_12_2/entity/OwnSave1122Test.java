package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** A mob's own writeEntityToNBT and readEntityFromNBT, called by a mod with a tag of its own. */
class OwnSave1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** The mixin that gives entities their view slot is not applied in a unit test. */
    private static final class Viewed extends Pig implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
        private Object view;

        Viewed(net.minecraft.world.level.Level level) {
            super(EntityType.PIG, level);
        }

        @Override
        public Object legacyconnector$slot1710() {
            return view;
        }

        @Override
        public void legacyconnector$setSlot1710(Object value) {
            view = value;
        }
    }

    private static final class Mob extends EntityCreature {
        final Pig pig;

        Mob(Pig pig) {
            super(pig);
            this.pig = pig;
        }

        static Mob make() throws ReflectiveOperationException {
            return new Mob(new Viewed(BlocksLevel.of(Map.of())));
        }
    }

    private static Mob full() throws ReflectiveOperationException {
        var mob = Mob.make();
        mob.pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(30);
        mob.pig.setHealth(25);
        mob.pig.setPersistenceRequired();
        mob.pig.setCanPickUpLoot(true);
        mob.pig.getActiveEffectsMap().put(MobEffects.POISON, new MobEffectInstance(MobEffects.POISON, 300, 1));
        mob.setItemStackToSlot(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        return mob;
    }

    private static void same(Mob back) {
        assertEquals(30, back.pig.getAttribute(Attributes.MAX_HEALTH).getBaseValue());
        assertEquals(25, back.pig.getHealth());
        assertTrue(back.pig.persistenceRequired);
        assertTrue(back.pig.canPickUpLoot());
        var poison = back.pig.getEffect(MobEffects.POISON);
        assertNotNull(poison);
        assertEquals(300, poison.getDuration());
        assertEquals(1, poison.getAmplifier());
        assertSame(Items.IRON_SWORD, back.getItemStackFromSlot(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.MAINHAND).getItem());
    }

    @Test
    void aModsTagHoldsTheOldKeys() throws ReflectiveOperationException {
        var tag = new NBTTagCompound();
        full().writeEntityToNBT(tag);
        assertEquals(25, tag.getFloat("Health"));
        assertTrue(tag.getBoolean("PersistenceRequired"));
        assertTrue(tag.getBoolean("CanPickUpLoot"));
        assertFalse(tag.getBoolean("Leashed"));
        assertEquals(1, tag.getTagList("ActiveEffects", 10).tagCount());
        var attributes = tag.getTagList("Attributes", 10);
        double health = 0;
        for (int i = 0; i < attributes.tagCount(); i++) {
            if (attributes.getCompoundTagAt(i).getString("Name").equals("generic.maxHealth")) health = attributes.getCompoundTagAt(i).getDouble("Base");
        }
        assertEquals(30, health);
        assertEquals(4, tag.getTagList("ArmorItems", 10).tagCount());
        assertEquals(2, tag.getTagList("HandItems", 10).tagCount());
        assertEquals(2, tag.getTagList("HandDropChances", 5).tagCount());
        var back = Mob.make();
        back.readEntityFromNBT(tag);
        same(back);
    }

    @Test
    void aTagOfThePresentGameIsReadToo() throws ReflectiveOperationException {
        var saved = new CompoundTag();
        full().pig.addAdditionalSaveData(saved);
        var back = Mob.make();
        back.readEntityFromNBT(new NBTTagCompound(saved));
        same(back);
    }

    @Test
    void theLayersOwnSaveHoldsNothingTwice() throws ReflectiveOperationException {
        var mob = full();
        var tag = new NBTTagCompound();
        mob.mcc$writeEntityToNBT(tag);
        assertEquals(new CompoundTag(), tag.mcc$modern());
        mob.mcc$readEntityFromNBT(tag);
        same(mob);
    }

    @Test
    void aLeadIsLookedForAgain() throws ReflectiveOperationException {
        var tag = new NBTTagCompound();
        Mob.make().writeEntityToNBT(tag);
        tag.setBoolean("Leashed", true);
        var leash = new NBTTagCompound();
        leash.setInteger("X", 4);
        leash.setInteger("Y", 70);
        leash.setInteger("Z", -9);
        tag.setTag("Leash", leash);
        var back = Mob.make();
        back.readEntityFromNBT(tag);
        var saved = new CompoundTag();
        back.pig.writeLeashData(saved, back.pig.getLeashData());
        assertEquals(net.minecraft.nbt.NbtUtils.writeBlockPos(new BlockPos(4, 70, -9)), saved.get("leash"));
        var id = new UUID(5, 6);
        leash = new NBTTagCompound();
        leash.setLong("UUIDMost", 5);
        leash.setLong("UUIDLeast", 6);
        tag.setTag("Leash", leash);
        back = Mob.make();
        back.readEntityFromNBT(tag);
        saved = new CompoundTag();
        back.pig.writeLeashData(saved, back.pig.getLeashData());
        assertEquals(id, saved.getCompound("leash").getUUID("UUID"));
        tag.setBoolean("Leashed", false);
        back.readEntityFromNBT(tag);
        assertNull(back.pig.getLeashData());
    }
}
