package org.kylepitcock.legacyconnector.v1_16_5.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.AlwaysTrueTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProcessorRule;
import net.minecraft.world.level.levelgen.structure.templatesystem.RandomBlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forward stage A1: 1.16's structure processor members that 1.21.1 dropped or changed. {@code StructureProcessorType.register(name, codec)} took a
 * {@code Codec} (1.20.5: a {@code MapCodec}) and registered into the game's processor registry, which is frozen by the time 1.16 mods call it (in
 * their deferred setup work); the processor's {@code getType()} answers what it returned, and structures name it by that id when they are saved.
 * {@code ProcessorLists.ADD/REMOVE_GILDED_BLACKSTONE} were rules of 1.16's bastion processor lists (1.21.1 keeps them private), built as 1.16 built
 * them; {@code BastionPieces.START} and {@code PillagerOutpostPools.START} were the start pools (1.21.1: keys of data pools).
 */
public final class Processors1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.16.5");

    private Processors1165() {
    }

    /**
     * 1.16's {@code StructureProcessorType.register(name, codec)}: the codec as the map codec of a native processor type, registered in the game's
     * structure processor registry under the name. 1.16 read a bare name in the vanilla namespace; mods register their own processors with it, so
     * a bare name goes to the namespace of the mod being loaded (the vanilla one when no mod is). A name that is taken returns the type already
     * there (a second registration fails on 1.21.1).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <P extends StructureProcessor> StructureProcessorType<P> register(String name, Codec<P> codec) {
        ResourceLocation id = name.indexOf(':') >= 0 ? ResourceLocation.parse(name) : ResourceLocation.fromNamespaceAndPath(callingNamespace(), name);
        StructureProcessorType<?> existing = BuiltInRegistries.STRUCTURE_PROCESSOR.get(id);
        if (existing != null) {
            LOG.warn("1.16 structure processor type {} is registered twice; the first registration stays", id);
            return (StructureProcessorType<P>) existing;
        }
        MapCodec<P> map = MapCodec.assumeMapUnsafe(codec);
        StructureProcessorType<P> type = () -> map;
        return (StructureProcessorType<P>) org.kylepitcock.legacyconnector.v1_20_1.migrate.MiscCompat.registerLate((net.minecraft.core.Registry) BuiltInRegistries.STRUCTURE_PROCESSOR,
                id, type);
    }

    /** The namespace of the mod being loaded: its own, not the layer's or NeoForge's (those mean no mod is). */
    static String callingNamespace() {
        try {
            net.neoforged.fml.ModContainer c = legacyconnector.v1_20_1.net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.activeContainer(
                    net.neoforged.fml.ModLoadingContext.get());
            String ns = c == null ? null : legacyconnector.v1_20_1.ForgeApi1201.originalNamespace(c.getNamespace());
            if (ns == null || ns.equals("neoforge") || ns.equals("minecraft") || ns.equals("legacyconnector")) return "minecraft";
            return ns;
        } catch (RuntimeException e) {
            return "minecraft";
        }
    }

    /** 1.16's {@code ProcessorLists.ADD_GILDED_BLACKSTONE}: one blackstone in a hundred becomes gilded. */
    public static ProcessorRule addGildedBlackstone(String field) {
        return new ProcessorRule(new RandomBlockMatchTest(Blocks.BLACKSTONE, 0.01F), AlwaysTrueTest.INSTANCE, Blocks.GILDED_BLACKSTONE.defaultBlockState());
    }

    /** 1.16's {@code ProcessorLists.REMOVE_GILDED_BLACKSTONE}: half the gilded blackstone becomes blackstone. */
    public static ProcessorRule removeGildedBlackstone(String field) {
        return new ProcessorRule(new RandomBlockMatchTest(Blocks.GILDED_BLACKSTONE, 0.5F), AlwaysTrueTest.INSTANCE, Blocks.BLACKSTONE.defaultBlockState());
    }

    /** 1.16's {@code BastionPieces.START}: the game's bastion start pool. */
    public static StructureTemplatePool bastionStart(String field) {
        return pool(net.minecraft.data.worldgen.BastionPieces.START);
    }

    /** 1.16's {@code PillagerOutpostPools.START}: the game's outpost start pool. */
    public static StructureTemplatePool outpostStart(String field) {
        return pool(net.minecraft.data.worldgen.PillagerOutpostPools.START);
    }

    private static StructureTemplatePool pool(ResourceKey<StructureTemplatePool> key) {
        return WorldgenData1165.vanilla().lookupOrThrow(Registries.TEMPLATE_POOL).getOrThrow(key).value();
    }
}
