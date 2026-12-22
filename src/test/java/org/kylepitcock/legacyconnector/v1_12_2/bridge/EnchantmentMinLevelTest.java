package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.function.Supplier;
import legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.core.data.CompatEnchantments;

/** The lowest level of a legacy enchantment ({@code getMinLevel}) reaches the 1.21.1 entry (#717: Supreme Protection is 10 to 10, the entry said 1 to 10). */
class EnchantmentMinLevelTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1122Test.bootstrap();
    }

    private static JsonObject generated(String name, int min, int max) {
        Enchantment e = new Enchantment(Enchantment.Rarity.COMMON, EnumEnchantmentType.WEAPON, new EntityEquipmentSlot[] {EntityEquipmentSlot.MAINHAND}) {
            @Override
            public int getMinLevel() {
                return min;
            }

            @Override
            public int getMaxLevel() {
                return max;
            }
        };
        e.setRegistryName(new ResourceLocation("minleveltest", name));
        Registries1122.ENCHANTMENTS.register(e);
        var out = new HashMap<String, Supplier<byte[]>>();
        Enchantments1122.contribute(out);
        return JsonParser.parseString(new String(out.get("data/minleveltest/enchantment/" + name + ".json").get(), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void theGeneratedEntryStatesItOnlyAboveOne() {
        assertEquals(10, generated("high", 10, 10).getAsJsonObject("effects").get("legacyconnector:min_level").getAsInt());
        assertFalse(generated("plain", 1, 5).has("effects"));
        assertEquals(4, generated("odd", 9, 4).getAsJsonObject("effects").get("legacyconnector:min_level").getAsInt(), "never above the highest level");
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void theGameReadsItBack() {
        var registry = (MappedRegistry<DataComponentType<?>>) (Registry) BuiltInRegistries.ENCHANTMENT_EFFECT_COMPONENT_TYPE;
        registry.unfreeze();
        CompatEnchantments.REGISTER.getEntries().forEach(h -> Registry.register(registry, h.getId(),
                DataComponentType.<Integer>builder().persistent(net.minecraft.util.ExtraCodecs.POSITIVE_INT).build()));
        registry.freeze();
        var json = new JsonObject();
        CompatEnchantments.writeMinLevel(json, 10, 10);
        var effects = EnchantmentEffectComponents.CODEC.parse(JsonOps.INSTANCE, json.get("effects")).getOrThrow();
        var definition = net.minecraft.world.item.enchantment.Enchantment.definition(HolderSet.empty(), 1, 10,
                net.minecraft.world.item.enchantment.Enchantment.constantCost(1), net.minecraft.world.item.enchantment.Enchantment.constantCost(2), 1);
        assertEquals(10, CompatEnchantments.minLevel(new net.minecraft.world.item.enchantment.Enchantment(Component.empty(), definition, HolderSet.empty(), effects), 1));
        assertEquals(1, CompatEnchantments.minLevel(new net.minecraft.world.item.enchantment.Enchantment(Component.empty(), definition, HolderSet.empty(),
                net.minecraft.core.component.DataComponentMap.EMPTY), 1));
    }

    /** The mixin names the command's lambdas: exactly one of the two reads the typed level. */
    @Test
    void theCommandReadsTheLevelInTheLambdaTheMixinNames() throws Exception {
        var node = new org.objectweb.asm.tree.ClassNode();
        try (var in = net.minecraft.server.commands.EnchantCommand.class.getResourceAsStream("EnchantCommand.class")) {
            new org.objectweb.asm.ClassReader(in).accept(node, 0);
        }
        int reads = 0;
        for (var m : node.methods) {
            if (!m.name.equals("lambda$register$5") && !m.name.equals("lambda$register$6")) continue;
            for (var i : m.instructions) if (i instanceof org.objectweb.asm.tree.MethodInsnNode c && c.name.equals("getInteger")) reads++;
        }
        assertEquals(1, reads);
    }
}
