package org.kylepitcock.legacyconnector.v1_20_1.compat.ironsspells;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import io.redspace.ironsspellbooks.item.weapons.StaffTier;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.HolderCompat;

/** The adapters for add-ons of Iron's Spells 'n Spellbooks, against the mod's native classes. What needs its registered components is checked in the game. */
class IronsSpellsCompatTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static List<ItemAttributeModifiers.Entry> modifiers(Item.Properties p) throws Exception {
        for (var m : Item.Properties.class.getDeclaredMethods()) {
            if (m.getReturnType() != DataComponentMap.class || m.getParameterCount() != 0) continue;
            m.setAccessible(true);
            return ((DataComponentMap) m.invoke(p)).getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers();
        }
        throw new AssertionError("no component getter");
    }

    private static double amount(List<ItemAttributeModifiers.Entry> all, Holder<Attribute> attribute) {
        return all.stream().filter(e -> e.attribute().equals(attribute) && e.slot() == EquipmentSlotGroup.MAINHAND).findFirst().orElseThrow().modifier().amount();
    }

    @Test
    void aWeaponKeepsItsDamageSpeedAndFurtherAttributes() throws Exception {
        AttributeModifier luck = HolderCompat.newModifier(new UUID(1, 2), "luck", 3, AttributeModifier.Operation.ADD_VALUE);
        var all = modifiers(IronsSpellsCompat.weapon(new Item.Properties(), 7, -2.4, Map.of(Attributes.LUCK.value(), luck)));
        assertEquals(3, all.size());
        assertEquals(7, amount(all, Attributes.ATTACK_DAMAGE));
        assertEquals(-2.4, amount(all, Attributes.ATTACK_SPEED));
        assertEquals(3, amount(all, Attributes.LUCK));
        assertEquals(Item.BASE_ATTACK_DAMAGE_ID, all.get(0).modifier().id());
    }

    @Test
    void aStaffTierGivesItsOwnValues() throws Exception {
        StaffTier tier = new StaffTier(4, -3, new AttributeContainer(Attributes.LUCK, 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        var all = modifiers(IronsSpellsCompat.staff(new Item.Properties(), tier));
        assertEquals(4, amount(all, Attributes.ATTACK_DAMAGE));
        assertEquals(-3, amount(all, Attributes.ATTACK_SPEED));
        assertEquals(0.5, amount(all, Attributes.LUCK));
    }

    @Test
    void aVanillaTierLeavesThePropertiesAlone() throws Exception {
        assertTrue(modifiers(IronsSpellsCompat.weapon(Tiers.IRON, new Item.Properties())).isEmpty());
    }

    @Test
    void everyEntryOfAMultimapBecomesAContainer() {
        Multimap<Attribute, AttributeModifier> map = ImmutableMultimap.of(
                Attributes.LUCK.value(), new AttributeModifier(ResourceLocation.parse("a:b"), 1, AttributeModifier.Operation.ADD_VALUE),
                Attributes.ARMOR.value(), new AttributeModifier(ResourceLocation.parse("a:c"), 2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        AttributeContainer[] all = IronsSpellsCompat.containers(IronsSpellsCompat.entries(map));
        assertEquals(2, all.length);
        assertEquals(new AttributeContainer(Attributes.LUCK, 1, AttributeModifier.Operation.ADD_VALUE), all[0]);
        assertEquals(new AttributeContainer(Attributes.ARMOR, 2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), all[1]);
    }

    /** An add-on's tier enum is made before its attributes exist, and attribute maps compare holders. */
    @Test
    void aPlainSupplierIsAskedLateAndEqualsTheRegistrysHolder() {
        AtomicInteger asked = new AtomicInteger();
        Holder<Attribute> late = IronsSpellsCompat.attribute((Supplier<Attribute>) () -> {
            asked.incrementAndGet();
            return Attributes.LUCK.value();
        });
        AttributeContainer container = new AttributeContainer(late, 1, AttributeModifier.Operation.ADD_VALUE);
        assertEquals(0, asked.get());
        Holder<Attribute> real = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(Attributes.LUCK.value());
        assertEquals(late, real);
        assertEquals(real, late);
        Map<Holder<Attribute>, String> map = new HashMap<>(Map.of(real, "x"));
        assertEquals("x", map.get(late));
        assertEquals("x", new HashMap<>(Map.of(late, "x")).get(real));
        container.createModifier("mainhand");
        assertEquals(1, asked.get());
    }

    @Test
    void aHolderPassesAsItIs() {
        var deferred = IronsSpellsCompat.trialSpawnerSpawnMob();
        assertSame(deferred, IronsSpellsCompat.sound(deferred));
        assertEquals(SoundEvents.TRIAL_SPAWNER_SPAWN_MOB, deferred.get());
    }

    @Test
    void aSchoolMadeWithLazyOptionalsAnswersItsAttributes() {
        SchoolType school = new SchoolType(ResourceLocation.parse("a:school"), ItemTags.PLANKS, Component.literal("s"),
                IronsSpellsCompat.attribute(LazyOptional.of(Attributes.LUCK::value)), IronsSpellsCompat.attribute(LazyOptional.of(Attributes.ARMOR::value)),
                IronsSpellsCompat.sound(LazyOptional.of(() -> SoundEvents.ANVIL_LAND)), DamageTypes.MAGIC);
        assertSame(Attributes.LUCK.value(), IronsSpellsCompat.powerAttribute(school).get());
        assertSame(Attributes.ARMOR.value(), IronsSpellsCompat.resistanceAttribute(school).get());
        assertSame(SoundEvents.ANVIL_LAND, school.getCastSound());
    }

    @Test
    void anImpactSoundIsAHolderWhateverTheAddOnAnswered() {
        Holder<?> real = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.ANVIL_LAND);
        assertEquals(real, IronsSpellsCompat.impactSound(Optional.of(SoundEvents.ANVIL_LAND)).get());
        assertEquals(real, IronsSpellsCompat.impactSound(Optional.of((Supplier<?>) () -> SoundEvents.ANVIL_LAND)).get());
        assertSame(real, IronsSpellsCompat.impactSound(Optional.of(real)).get());
        assertTrue(IronsSpellsCompat.impactSound(Optional.empty()).isEmpty());
        assertTrue(IronsSpellsCompat.impactSound(null).isEmpty());
    }

    @Test
    void anOwnerGetterIsTheGoalsSupplier() {
        assertEquals(null, IronsSpellsCompat.owner(() -> null).get());
    }

    @Test
    void theModifierUuidIsTheOneOfItsId() {
        assertEquals(UUID.nameUUIDFromBytes("irons_spellbooks:config".getBytes()), AttributeHelper.uuidFromId(ResourceLocation.parse("irons_spellbooks:config")));
    }
}
    /** A 1.20.1 school may have no resistance attribute: {@code getResistanceFor} asks the entity's attribute map, which must answer "none" and not throw. */
    @Test
    void aSchoolWithoutAResistanceHasAHolderNoMapContains() {
        SchoolType school = new SchoolType(ResourceLocation.parse("a:plain"), ItemTags.PLANKS, Component.literal("s"),
                IronsSpellsCompat.attribute(LazyOptional.of(Attributes.LUCK::value)), IronsSpellsCompat.attribute(LazyOptional.empty()),
                IronsSpellsCompat.sound(LazyOptional.of(() -> SoundEvents.ANVIL_LAND)), DamageTypes.MAGIC);
        assertEquals(null, IronsSpellsCompat.resistanceAttribute(school).get());
        Holder<Attribute> none = IronsSpellsCompat.attribute(LazyOptional.empty());
        assertEquals(false, new HashMap<>(Map.of(Attributes.LUCK, "x")).containsKey(none));
        assertEquals(false, none.isBound() || none.is(Attributes.LUCK.getKey()) || none.unwrapKey().isPresent() || none.equals(Attributes.LUCK));
        var empty = new net.minecraft.world.entity.ai.attributes.AttributeMap(net.minecraft.world.entity.ai.attributes.AttributeSupplier.builder().add(Attributes.LUCK).build());
        assertEquals(false, empty.hasAttribute(none));
    }

