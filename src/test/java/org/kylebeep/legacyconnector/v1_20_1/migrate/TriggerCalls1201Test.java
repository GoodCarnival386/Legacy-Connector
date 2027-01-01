package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.critereon.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A 1.20.1 condition from a finished predicate is the one 1.21.1's own factory makes of it, and its criterion knows the trigger. */
class TriggerCalls1201Test {
    private static EntityPredicate pig;

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        pig = EntityPredicate.Builder.entity().of(EntityType.PIG).build();
    }

    private static <T extends CriterionTriggerInstance> void same(net.minecraft.advancements.Criterion<T> todays, T made) {
        var criterion = Round6Compat.newCriterion(made);
        var ops = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY)
                .createSerializationContext(JsonOps.INSTANCE);
        assertSame(todays.trigger(), criterion.trigger());
        assertEquals(todays.trigger().codec().encodeStart(ops, todays.triggerInstance()).getOrThrow(),
                todays.trigger().codec().encodeStart(ops, made).getOrThrow());
    }

    @Test
    void killsAndHits() {
        var some = Optional.of(pig);
        same(KilledTrigger.TriggerInstance.playerKilledEntity(some), TriggerCalls1201.playerKilledEntity(pig));
        same(KilledTrigger.TriggerInstance.entityKilledPlayer(some), TriggerCalls1201.entityKilledPlayer(pig));
        same(PlayerHurtEntityTrigger.TriggerInstance.playerHurtEntity(some), TriggerCalls1201.playerHurtEntity(pig));
        var blocked = DamagePredicate.Builder.damageInstance().blocked(true);
        same(PlayerHurtEntityTrigger.TriggerInstance.playerHurtEntity(Optional.of(blocked.build()), some), TriggerCalls1201.playerHurtEntity(blocked, pig));
        same(PlayerHurtEntityTrigger.TriggerInstance.playerHurtEntityWithDamage(blocked), TriggerCalls1201.playerHurtEntity(blocked));
    }

    @Test
    void effectsPlacesAndAnimals() {
        var poison = MobEffectsPredicate.Builder.effects().and(net.minecraft.world.effect.MobEffects.POISON);
        same(EffectsChangedTrigger.TriggerInstance.hasEffects(poison), TriggerCalls1201.hasEffects(poison.build().orElseThrow()));
        same(PlayerTrigger.TriggerInstance.located(Optional.of(pig)), TriggerCalls1201.located(pig));
        same(TameAnimalTrigger.TriggerInstance.tamedAnimal(EntityPredicate.Builder.entity().of(EntityType.PIG)), TriggerCalls1201.tamedAnimal(pig));
        var far = DistancePredicate.vertical(MinMaxBounds.Doubles.atLeast(5));
        var high = LocationPredicate.Builder.atYLocation(MinMaxBounds.Doubles.atLeast(100));
        var player = EntityPredicate.Builder.entity().of(EntityType.PLAYER);
        same(DistanceTrigger.TriggerInstance.fallFromHeight(player, far, high), TriggerCalls1201.fallFromHeight(player, far, high.build()));
    }

    /** Every row has its helper: a static call as it is, a constructor's answer is the object, a call on an object has that first. */
    @Test
    void everyRowHasItsHelper() throws Exception {
        var have = new java.util.HashSet<String>();
        for (var m : TriggerCalls1201.class.getDeclaredMethods()) if (java.lang.reflect.Modifier.isPublic(m.getModifiers()))
            have.add(m.getName() + org.objectweb.asm.Type.getMethodDescriptor(m));
        int rows = 0;
        try (var in = new java.io.BufferedReader(new java.io.InputStreamReader(
                TriggerCalls1201Test.class.getResourceAsStream("/legacyconnector/forward/1.20.1/mc-calls.tsv"), java.nio.charset.StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null;) {
                String[] c = line.split("\t");
                if (c.length < 5 || !c[3].equals("TriggerCalls1201")) continue;
                rows++;
                String owner = "L" + c[0] + ";", form = c[4] + c[2];
                if (c[1].equals("<init>")) form = form.substring(0, form.length() - 1) + owner;
                String onObject = c[4] + "(" + owner + c[2].substring(1);
                assertTrue(have.contains(form) || have.contains(onObject), line);
            }
        }
        assertEquals(36, rows);
    }

    /** 1.20.1's ANY asked nothing, so an effect nobody gave counts. */
    @Test
    void anyEntityIsNoQuestion() {
        var any = EntityPredicate.Builder.entity().build();
        assertTrue(TriggerCalls1201.gotEffectsFrom(any).source().isEmpty());
        assertTrue(TriggerCalls1201.playerKilledEntity(any).entityPredicate().isEmpty());
    }

    @Test
    void itemsAndLoot() {
        var pearl = ItemPredicate.Builder.item().of(net.minecraft.world.item.Items.CROSSBOW).build();
        var worn = MinMaxBounds.Ints.atMost(3);
        same(ItemDurabilityTrigger.TriggerInstance.changedDurability(Optional.of(pearl), worn), TriggerCalls1201.changedDurability(pearl, worn));
        same(ShotCrossbowTrigger.TriggerInstance.shotCrossbow(Optional.of(pearl)), TriggerCalls1201.shotCrossbow(pearl));
        var id = ResourceLocation.withDefaultNamespace("chests/end_city_treasure");
        var table = TriggerCalls1201.lootTableUsed(id);
        assertTrue(TriggerCalls1201.lootTableMatches(table, id));
        assertFalse(TriggerCalls1201.lootTableMatches(table, ResourceLocation.withDefaultNamespace("chests/igloo_chest")));
        assertSame(CriteriaTriggers.GENERATE_LOOT, Round6Compat.newCriterion(table).trigger());
    }

    @Test
    void thePlayerAndTheAdvancement() {
        var jumps = MinMaxBounds.Ints.atLeast(7);
        var asked = TriggerCalls1201.setGameType(TriggerCalls1201.setLookingAt(TriggerCalls1201.addStat(PlayerPredicate.Builder.player(),
                Stats.CUSTOM.get(Stats.JUMP), jumps), pig), GameType.ADVENTURE).build();
        assertEquals(jumps, asked.stats().get(0).range());
        assertEquals(Stats.JUMP, asked.stats().get(0).value().value());
        assertEquals(List.of(GameType.ADVENTURE), asked.gameType().types());
        assertEquals(Optional.of(pig), asked.lookingAt());
        var built = TriggerCalls1201.requirements(Advancement.Builder.advancement().addCriterion("a", PlayerTrigger.TriggerInstance.tick())
                .addCriterion("b", PlayerTrigger.TriggerInstance.tick()), new String[][] {{"a", "b"}}).build(ResourceLocation.withDefaultNamespace("x"));
        assertEquals(List.of(List.of("a", "b")), built.value().requirements().requirements());
        var id = ResourceLocation.withDefaultNamespace("chests/igloo_chest");
        var rewards = TriggerCalls1201.rewards(5, new ResourceLocation[] {id}, new ResourceLocation[] {id}, MiscCompat.noCacheableFunction());
        assertEquals(5, rewards.experience());
        assertEquals(id, rewards.loot().get(0).location());
        assertEquals(List.of(id), rewards.recipes());
        assertTrue(rewards.function().isEmpty());
    }
}
