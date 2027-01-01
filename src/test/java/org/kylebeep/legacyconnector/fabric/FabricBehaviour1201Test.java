package org.kylebeep.legacyconnector.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.fabric.v1_16_5.LegacyServerStopCallback;
import org.kylebeep.legacyconnector.fabric.v1_16_5.LegacyServerTickCallback;
import org.kylebeep.legacyconnector.fabric.v1_20_1.FabricObjects;
import org.kylebeep.legacyconnector.v1_20_1.migrate.CritCompat;

/** What translated Fabric mods get from the layer: the old tick and stop callbacks, and FabricItem's attribute modifiers. */
class FabricBehaviour1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void oldServerCallbacksFollowTheLifecycleEvents() {
        List<String> called = new ArrayList<>();
        LegacyServerTickCallback.EVENT.register(server -> called.add("tick"));
        LegacyServerStopCallback.EVENT.register(server -> called.add("stop"));
        ServerTickEvents.END_SERVER_TICK.invoker().onEndTick(null);
        ServerLifecycleEvents.SERVER_STOPPING.invoker().onServerStopping(null);
        assertEquals(List.of("tick", "stop"), called);
    }

    /** Armor keeps its values in what the item answers for a stack, not in the component: a super call must not come back empty. */
    @Test
    void theDefaultAttributeModifiersAreTheItemsOwnForTheSlot() {
        var chest = FabricObjects.attributeModifiers(Items.IRON_CHESTPLATE, new ItemStack(Items.IRON_CHESTPLATE), EquipmentSlot.CHEST);
        assertTrue(chest.containsKey(Attributes.ARMOR.value()), chest.toString());
        assertTrue(FabricObjects.attributeModifiers(Items.IRON_CHESTPLATE, new ItemStack(Items.IRON_CHESTPLATE), EquipmentSlot.MAINHAND).isEmpty());
        var sword = FabricObjects.attributeModifiers(Items.IRON_SWORD, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        assertTrue(sword.containsKey(Attributes.ATTACK_DAMAGE.value()), sword.toString());
        assertFalse(sword.containsKey(Attributes.ARMOR.value()));
    }

    @Test
    void anOldEquipmentPredicateIsReadFromItsJson() {
        var predicate = CritCompat.equipmentFromJson(JsonParser.parseString("{\"head\":{\"items\":[\"minecraft:diamond_helmet\"]}}"));
        assertTrue(predicate.head().isPresent());
        assertTrue(predicate.head().get().test(new ItemStack(Items.DIAMOND_HELMET)));
        assertFalse(predicate.head().get().test(new ItemStack(Items.IRON_HELMET)));
    }
}
