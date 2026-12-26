package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The game asks every pack for its {@code filter} section, which 1.19 brought. A mod's own pack written before that answers any section with what it has for
 * {@code pack} or with an empty object (Ice and Fire 1.18.2's generated data), and the parse error ended the world's loading. Such a pack filters nothing,
 * as the game already decides for a pack whose section it cannot read from disk.
 */
@Mixin(MultiPackResourceManager.class)
public abstract class PackFilterSectionMixin {
    @WrapOperation(method = "getPackFilterSection", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/packs/PackResources;getMetadataSection(Lnet/minecraft/server/packs/metadata/MetadataSectionSerializer;)Ljava/lang/Object;"))
    private Object legacyconnector$unreadableFilter(PackResources pack, MetadataSectionSerializer<?> section, Operation<Object> original) {
        try {
            return original.call(pack, section);
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/Packs").warn("The pack {} has no readable filter section: {}", pack.packId(), e.toString());
            return null;
        }
    }
}
