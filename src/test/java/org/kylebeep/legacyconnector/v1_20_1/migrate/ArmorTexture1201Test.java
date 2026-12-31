package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The armor layer asks its own {@code getArmorResource}, as Forge's did to 1.20.1; the method answers with the game's choice where no mod does. */
class ArmorTexture1201Test {
    private static final ResourceLocation GAME = ResourceLocation.withDefaultNamespace("game"), MOD = ResourceLocation.withDefaultNamespace("mod");
    private static ItemStack helmet;

    /** The layer as the mixin makes it. */
    private static class Layer implements LegacyArmorResource {
        @Override
        public ResourceLocation getArmorResource(Entity entity, ItemStack stack, EquipmentSlot slot, String type) {
            return ArmorTexture1201.answer(this, entity, stack, slot, type);
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        helmet = new ItemStack(Items.IRON_HELMET);
    }

    private static ResourceLocation ask(Object layer, String type) {
        return ArmorTexture1201.ask(layer, null, helmet, EquipmentSlot.HEAD, type, () -> GAME);
    }

    @Test
    void withoutAModTheGamesTextureStays() {
        assertSame(GAME, ask(new Layer(), null));
        assertSame(GAME, ask(new Layer(), "overlay"));
        assertSame(GAME, ask(new Object(), null));
    }

    @Test
    void aModNamesTheTextureOfItsPieces() {
        Layer own = new Layer() {
            @Override
            public ResourceLocation getArmorResource(Entity entity, ItemStack stack, EquipmentSlot slot, String type) {
                return stack == helmet && slot == EquipmentSlot.HEAD ? "overlay".equals(type) ? null : MOD : super.getArmorResource(entity, stack, slot, type);
            }
        };
        assertSame(MOD, ask(own, null));
        assertSame(GAME, ask(own, "overlay"), "null is no answer");
    }

    /** A mod asks the layer by itself, in the middle of a piece or at any time: Forge's rule for that stack, not the piece being drawn. */
    @Test
    void anotherStackIsAnsweredByForgesRule() {
        ItemStack gold = new ItemStack(Items.GOLDEN_LEGGINGS);
        ResourceLocation golden = ResourceLocation.withDefaultNamespace("textures/models/armor/gold_layer_2.png");
        Layer own = new Layer() {
            @Override
            public ResourceLocation getArmorResource(Entity entity, ItemStack stack, EquipmentSlot slot, String type) {
                return super.getArmorResource(entity, gold, EquipmentSlot.LEGS, type);
            }
        };
        assertEquals(golden, ask(own, null));
        assertEquals(golden, new Layer().getArmorResource(null, gold, EquipmentSlot.LEGS, null));
        assertEquals(ResourceLocation.withDefaultNamespace("textures/models/armor/iron_layer_1.png"), new Layer().getArmorResource(null, helmet, EquipmentSlot.HEAD, null));
    }
}
