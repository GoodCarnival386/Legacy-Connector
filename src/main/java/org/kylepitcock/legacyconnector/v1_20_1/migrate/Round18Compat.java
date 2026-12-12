package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonElement;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.JsonOps;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.trading.MerchantOffers;

/**
 * 1.20.1 calls that reached 1.21.1 with no target (found by scanning translated jars against the 1.21.1 member index): an advancement's
 * rewards and their JSON form, particle parsing with a single registry lookup, and merchant offers read from / written to a buffer.
 */
public final class Round18Compat {
    private Round18Compat() {}

    /** {@code Advancement.getRewards()}: the old class is the holder now, its rewards are on the record. */
    public static AdvancementRewards rewards(AdvancementHolder holder) {
        return holder.value().rewards();
    }

    /** {@code AdvancementRewards.serializeToJson()}: the rewards' codec writes the same JSON. */
    public static JsonElement rewardsToJson(AdvancementRewards rewards) {
        return AdvancementRewards.CODEC.encodeStart(JsonOps.INSTANCE, rewards).getOrThrow();
    }

    /**
     * {@code ParticleArgument.readParticle(reader, HolderLookup<ParticleType<?>>)}: 1.21.1 takes the whole registry provider (particle options
     * can name items and blocks); the running game's, else one made of the lookup the mod passed.
     */
    public static ParticleOptions readParticle(StringReader reader, HolderLookup<?> lookup) throws CommandSyntaxException {
        HolderLookup.Provider provider = MigrateContext.provider();
        if (provider == null && lookup instanceof HolderLookup.RegistryLookup<?> registry) provider = HolderLookup.Provider.create(java.util.stream.Stream.of(registry));
        return ParticleArgument.readParticle(reader, provider);
    }

    /** {@code MerchantOffers.createFromStream(buf)}: the offers' stream codec. */
    public static MerchantOffers offersFromStream(FriendlyByteBuf buf) {
        return MerchantOffers.STREAM_CODEC.decode(registryBuf(buf));
    }

    /** {@code MerchantOffers.writeToStream(buf)}: the offers' stream codec. */
    public static void offersToStream(MerchantOffers offers, FriendlyByteBuf buf) {
        MerchantOffers.STREAM_CODEC.encode(registryBuf(buf), offers);
    }

    private static RegistryFriendlyByteBuf registryBuf(FriendlyByteBuf buf) {
        return buf instanceof RegistryFriendlyByteBuf r ? r : new RegistryFriendlyByteBuf(buf, MigrateContext.registries());
    }
}
