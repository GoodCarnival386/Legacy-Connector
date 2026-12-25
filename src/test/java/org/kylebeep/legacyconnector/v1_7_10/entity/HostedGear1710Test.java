package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Guard1710;

/** What a mod's own mob (one the layer hosts) holds and wears, and how likely that drops: the mod's array decides. */
class HostedGear1710Test {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** The mixin that gives entities their view slot is not applied in a unit test. */
    static final class Host extends LegacyMobHost implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
        private Object view; // no initial value: set while the super constructor runs

        @SuppressWarnings({"unchecked", "rawtypes"})
        Host(Guard1710 guard) throws ReflectiveOperationException {
            super((EntityType) EntityType.PIG, BlocksLevel.of(Map.of()), guard);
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

    static LegacyMobHost host(Guard1710 guard) throws ReflectiveOperationException {
        return new Host(guard);
    }

    private static NBTTagCompound tagOf(Guard1710 guard) {
        var tag = new NBTTagCompound();
        guard.writeToNBT(tag);
        return tag;
    }

    /** 1.7.10 left the chances alone when the tag did not name them. */
    @Test
    void theModsChanceStaysWhenTheTagDoesNotNameIt() throws Exception {
        var guard = new Guard1710();
        host(guard);
        var tag = tagOf(guard);
        tag.removeTag("DropChances");
        guard.chances()[0] = 0.5F;
        guard.readEntityFromNBT(tag);
        assertEquals(0.5F, guard.chances()[0]);
    }

    /** An item a mob only shows is none it has: it would be saved and dropped as one. */
    @Test
    void anItemThatIsOnlyShownDoesNotBecomeReal() throws Exception {
        var guard = new Guard1710();
        var host = host(guard);
        var tag = tagOf(guard);
        tag.removeTag("Equipment");
        guard.shown = new ItemStack(Items.iron_sword);
        assertSame(net.minecraft.world.item.Items.IRON_SWORD, host.getItemBySlot(EquipmentSlot.MAINHAND).getItem(), "shown");
        guard.readEntityFromNBT(tag);
        assertTrue(host.getHandSlots().iterator().next().isEmpty(), "in the hand");
    }
}
