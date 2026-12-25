package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.CatVariant;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.pools.LegacySinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;

/** Members of 1.16.5 to 1.20.1 that 1.21.1 has in another form; rows in the mc-calls tables. */
public final class LateGaps1201 {
    private LateGaps1201() {
    }

    /** {@code Cat.getVariant()}: 1.21.1 answers the variant's holder. */
    public static CatVariant catVariant(Cat cat) {
        return cat.getVariant().value();
    }

    /** {@code StructurePoolElement.legacy(id, processors)} of 1.17.1 and older: the list is given as a holder now. */
    public static Function<?, LegacySinglePoolElement> legacyElement(String id, StructureProcessorList processors) {
        return StructurePoolElement.legacy(id, Holder.direct(processors));
    }

    /** {@code SinglePoolElement.single(id, processors)} of 1.17.1 and older. */
    public static Function<?, SinglePoolElement> singleElement(String id, StructureProcessorList processors) {
        return StructurePoolElement.single(id, Holder.direct(processors));
    }

    /**
     * {@code VillagerType.registerBiomeType(biome, type)} (Forge 1.20.1): the biome's villagers are of that type. NeoForge's {@code byBiome} asks its data
     * map first and then the vanilla map, so the vanilla map is still where an unlisted biome is looked up.
     */
    @SuppressWarnings("unchecked")
    public static void registerBiomeType(ResourceKey<?> biome, VillagerType type) {
        try {
            var field = VillagerType.class.getDeclaredField("BY_BIOME");
            field.setAccessible(true);
            ((Map<Object, VillagerType>) field.get(null)).put(biome, type);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("VillagerType.BY_BIOME is not reachable", e);
        }
    }

    /** {@code new ClientboundAddPlayerPacket(player)}: since 1.20.2 a player is added with the entity packet. */
    public static ClientboundAddEntityPacket addPlayer(Player player) {
        return new ClientboundAddEntityPacket(player, 0, player.blockPosition());
    }

    /**
     * {@code new ClientboundResourcePackPacket(url, hash, required, prompt)}: 1.20.1 had one server pack, which the next one replaced, so every pack
     * sent this way has the same id.
     */
    public static ClientboundResourcePackPushPacket resourcePack(String url, String hash, boolean required, Component prompt) {
        UUID one = UUID.nameUUIDFromBytes("legacyconnector:server-resource-pack".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return new ClientboundResourcePackPushPacket(one, url, hash, required, Optional.ofNullable(prompt));
    }

    /** 1.17's {@code Features$States.AIR}. */
    public static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    public static BlockState calcite() {
        return Blocks.CALCITE.defaultBlockState();
    }

    public static BlockState smoothBasalt() {
        return Blocks.SMOOTH_BASALT.defaultBlockState();
    }

    /** {@code GameTestHelper.makeMockSurvivalPlayer()}. */
    public static Player mockSurvivalPlayer(GameTestHelper helper) {
        return helper.makeMockPlayer(GameType.SURVIVAL);
    }
}
