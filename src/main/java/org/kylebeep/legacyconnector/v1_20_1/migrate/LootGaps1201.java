package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.LightningBoltPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SequenceFunction;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;

/** 1.20.1 members that loot and particle code reads and 1.21.1 shapes differently. */
public final class LootGaps1201 {
    private LootGaps1201() {}

    /** {@code IGlobalLootModifier.codec()} was a {@code Codec}. */
    public static Codec<?> modifierCodec(IGlobalLootModifier modifier) {
        return modifier.codec().codec();
    }

    /** {@code ParticleType.codec()} was a {@code Codec}. */
    public static Codec<?> particleCodec(ParticleType<?> type) {
        return type.codec().codec();
    }

    /** {@code super.codec()} of a {@code SimpleParticleType} subclass: the game's unit codec, not the override again. */
    public static Codec<?> simpleParticleCodec(SimpleParticleType type) {
        return MapCodec.unit(type::getType).codec();
    }

    public static MinMaxBounds.Ints blocksSetOnFire(LightningBoltPredicate predicate) {
        return predicate.blocksSetOnFire();
    }

    /** 1.20.1's field held {@code EntityPredicate.ANY} when the file named none. */
    public static EntityPredicate entityStruck(LightningBoltPredicate predicate) {
        return predicate.entityStruck().orElseGet(CritCompat::anyEntity);
    }

    /** {@code LootDataManager.FunctionSequence.functions} was an array. */
    public static LootItemFunction[] functions(SequenceFunction sequence) {
        return sequence.functions.toArray(new LootItemFunction[0]);
    }
}
