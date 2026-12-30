package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/** A legacy renderer's armour layer is all the armour its mob shows; over a modern renderer the game's own pieces are drawn already. */
class LegacyMobArmour1122Test {
    abstract static class Mob extends EntityLivingBase {
        ItemStack chest;

        Mob() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public ItemStack getItemStackFromSlot(EntityEquipmentSlot slot) {
            return slot == EntityEquipmentSlot.CHEST ? chest : ItemStack.EMPTY;
        }
    }

    static class Body extends Mob {}

    /** Records the pieces the layer goes on to draw (no model: it stops there). */
    static class Asked extends LayerBipedArmor {
        final List<EntityEquipmentSlot> slots = new ArrayList<>();

        Asked() {
            super(null);
        }

        @Override
        public ModelBiped getArmorModelHook(EntityLivingBase entity, ItemStack stack, EntityEquipmentSlot slot, ModelBiped model) {
            slots.add(slot);
            return null;
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @AfterEach
    void nobodyElseDraws() {
        overModern(null);
    }

    /** By name, so that this class compiles against a layer without the field. */
    private static void overModern(EntityLivingBase wearer) {
        try {
            LayerArmorBase.class.getField("mcc$armoredByTheGame").set(null, wearer);
        } catch (NoSuchFieldException e) {
            // nothing to tell
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }

    private static List<EntityEquipmentSlot> drawn(Mob mob) {
        Asked layer = new Asked();
        layer.doRenderLayer(mob, 0, 0, 0, 0, 0, 0, 0.0625F);
        return layer.slots;
    }

    private static ItemStack netherite() {
        return Stacks1122.view(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_CHESTPLATE));
    }

    @Test
    void laterArmourShowsOnAMobALegacyRendererDraws() throws ReflectiveOperationException {
        Mob mob = Allocated.of(Body.class);
        mob.chest = netherite();
        assertEquals(List.of(EntityEquipmentSlot.CHEST), drawn(mob), "nothing else draws it");
    }

    @Test
    void theGamesArmourIsNotDrawnTwiceOverAModernRenderer() throws ReflectiveOperationException {
        Mob mob = Allocated.of(Body.class);
        mob.chest = new ItemStack(Items.IRON_CHESTPLATE);
        assertEquals(List.of(EntityEquipmentSlot.CHEST), drawn(mob));
        overModern(mob);
        assertEquals(List.of(), drawn(mob), "the modern armour layer drew it");
    }

    @Test
    void laterArmourKeepsItsOwnTexture() {
        ItemStack stack = netherite();
        assertEquals("minecraft:textures/models/armor/netherite_layer_1.png",
                new Asked().getArmorResource(null, stack, EntityEquipmentSlot.CHEST, null).toString());
    }
}
