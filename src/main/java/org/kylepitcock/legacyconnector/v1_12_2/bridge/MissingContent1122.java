package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import com.google.common.collect.ArrayListMultimap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.event.RegistryEvent.MissingMappings;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.event.FMLMissingMappingsEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.event.FMLMissingMappingsEvent.MissingMapping;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;
import net.minecraft.core.registries.BuiltInRegistries;
import org.kylepitcock.legacyconnector.core.MissingContent;

/** {@link MissingContent} for 1.12.2 mods ({@code RegistryEvent.MissingMappings}) and the 1.8.9 to 1.11.2 mods hosted with them ({@code FMLMissingMappingsEvent}). */
public final class MissingContent1122 implements MissingContent.Lane {
    private final Consumer<FMLMissingMappingsEvent> toMods;
    private final Consumer<MissingMappings<?>> toBus;

    public MissingContent1122(Consumer<FMLMissingMappingsEvent> toMods, Consumer<MissingMappings<?>> toBus) {
        this.toMods = toMods;
        this.toBus = toBus;
    }

    @Override
    public void collect(MissingContent.Names out) {
        for (Block block : BlockBridge1122.modBlocks()) {
            var modern = BlockBridge1122.modern(block);
            if (block.getRegistryName() == null || modern == null) continue;
            var id = BuiltInRegistries.BLOCK.getKey(modern);
            if (BuiltInRegistries.BLOCK.containsKey(id)) out.add(true, id, block.getRegistryName().toString(), 0);
        }
        for (Item item : ItemBridge1122.modItems()) {
            if (item.getRegistryName() == null) continue;
            ItemBridge1122.variants(item).forEach((meta, modern) -> {
                if (BuiltInRegistries.ITEM.getResourceKey(modern).isPresent()) {
                    out.add(false, BuiltInRegistries.ITEM.getKey(modern), item.getRegistryName().toString(), meta);
                }
            });
        }
    }

    @Override
    public void ask(List<MissingContent.Missing> missing) {
        ArrayListMultimap<String, MissingMapping> byMod = ArrayListMultimap.create();
        Map<MissingContent.Missing, MissingMapping> asked = new IdentityHashMap<>();
        for (MissingContent.Missing m : missing) {
            ResourceLocation name = new ResourceLocation(m.name);
            MissingMapping mapping = new MissingMapping(m.block ? GameRegistry.Type.BLOCK : GameRegistry.Type.ITEM, name, m.id);
            asked.put(m, mapping);
            byMod.put(name.getNamespace(), mapping);
        }
        toMods.accept(new FMLMissingMappingsEvent(byMod));
        asked.forEach((m, mapping) -> {
            m.target = mapping.getAction() == FMLMissingMappingsEvent.Action.REMAP ? mapping.getTarget() : null;
            m.handled = mapping.getAction() == FMLMissingMappingsEvent.Action.IGNORE || mapping.getAction() == FMLMissingMappingsEvent.Action.BLOCKONLY;
        });
        postRegistry("blocks", Registries1122.BLOCKS, missing.stream().filter(m -> m.block).toList());
        postRegistry("items", Registries1122.ITEMS, missing.stream().filter(m -> !m.block).toList());
    }

    private <T extends IForgeRegistryEntry<T>> void postRegistry(String name, IForgeRegistry<T> registry, List<MissingContent.Missing> missing) {
        if (missing.isEmpty()) return;
        Map<MissingContent.Missing, MissingMappings.Mapping<T>> asked = new IdentityHashMap<>();
        List<MissingMappings.Mapping<T>> all = new java.util.ArrayList<>();
        for (MissingContent.Missing m : missing) {
            var mapping = new MissingMappings.Mapping<>(registry, new ResourceLocation(m.name), m.id);
            asked.put(m, mapping);
            all.add(mapping);
        }
        toBus.accept(new MissingMappings<>(new ResourceLocation("minecraft", name), registry, all));
        asked.forEach((m, mapping) -> {
            if (mapping.getAction() == MissingMappings.Action.REMAP) m.target = mapping.getTarget();
            else if (mapping.getAction() == MissingMappings.Action.IGNORE) m.handled = true;
        });
    }

    @Override
    public net.minecraft.resources.ResourceLocation idOf(boolean block, Object target, int meta) {
        if (block) {
            var modern = BlockBridge1122.modern((Block) target);
            if (modern == null && ((Block) target).mcc$modern instanceof net.minecraft.world.level.block.Block b) modern = b;
            return modern == null ? null : BuiltInRegistries.BLOCK.getKey(modern);
        }
        var modern = ItemBridge1122.modern((Item) target, meta);
        return modern == null ? null : BuiltInRegistries.ITEM.getKey(modern);
    }
}
