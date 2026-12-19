package org.kylepitcock.legacyconnector.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.LegacyTagFolders1165;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.TagBuilder1182;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A registry a legacy mod made with Forge 36's {@code tagFolder} ({@link LegacyTagFolders1165}) also has the tag files of that folder: they are read with
 * the same loader and come before the entries of the 1.21.1 folder, where Forge 36 had only the legacy one.
 */
@Mixin(TagLoader.class)
public abstract class TagLoaderLegacyFolderMixin<T> {
    @Shadow @Final private String directory;
    @Shadow @Final Function<ResourceLocation, Optional<? extends T>> idToValue;

    @Inject(method = "load", at = @At("RETURN"), require = 0)
    private void legacyconnector$legacyTagFolder(ResourceManager manager, CallbackInfoReturnable<Map<ResourceLocation, List<TagLoader.EntryWithSource>>> cir) {
        String legacy = LegacyTagFolders1165.legacyFolder(directory);
        if (legacy == null) return;
        Map<ResourceLocation, List<TagLoader.EntryWithSource>> tags = cir.getReturnValue();
        new TagLoader<T>(idToValue, legacy).load(manager).forEach((id, entries) -> {
            // the list kind load() makes (TagBuilder1182 while the hosting is on): hooks of the legacy tag loader cast to it
            List<TagLoader.EntryWithSource> merged = TagBuilder1182.hosting() ? new TagBuilder1182() : new ArrayList<>();
            merged.addAll(entries);
            List<TagLoader.EntryWithSource> modern = tags.get(id);
            if (modern != null) merged.addAll(modern);
            tags.put(id, merged);
        });
    }
}
