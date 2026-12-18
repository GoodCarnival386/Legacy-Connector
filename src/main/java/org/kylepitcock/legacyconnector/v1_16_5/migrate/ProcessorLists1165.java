package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.AbstractList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * 1.16's {@code ProcessorLists} constants were the processor lists themselves; since 1.19.3 they are keys of data (forward stage A1 reads the key and
 * gets a list here). A mod builds its jigsaw pools with them while it loads, before a world has the lists, so the list reads the world's list of that
 * key each time it is used (structures are placed with a server running); with no server it is empty.
 */
public final class ProcessorLists1165 {
    private ProcessorLists1165() {}

    /** {@code ProcessorLists.EMPTY}: no processors (1.21.1 has no key for it). */
    public static StructureProcessorList empty() {
        return new StructureProcessorList(List.of());
    }

    /** A {@code ProcessorLists} constant: the running world's list of the key. */
    public static StructureProcessorList lazy(ResourceKey<StructureProcessorList> key) {
        return new StructureProcessorList(new WorldList(key));
    }

    private static final class WorldList extends AbstractList<StructureProcessor> {
        private final ResourceKey<StructureProcessorList> key;

        WorldList(ResourceKey<StructureProcessorList> key) {
            this.key = key;
        }

        private List<StructureProcessor> current() {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null) return List.of();
            return server.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST).getOptional(key).map(StructureProcessorList::list).orElse(List.of());
        }

        @Override
        public StructureProcessor get(int index) {
            return current().get(index);
        }

        @Override
        public int size() {
            return current().size();
        }

        @Override
        public String toString() {
            return "ProcessorList[" + key.location() + "]";
        }
    }
}
