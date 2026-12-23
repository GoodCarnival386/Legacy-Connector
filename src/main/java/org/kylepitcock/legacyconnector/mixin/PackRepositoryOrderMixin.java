package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.kylepitcock.legacyconnector.core.pack.GeneratedPackOrder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Whatever order options.txt or the resource pack screen gives, the generated assets are above the mods' own ({@link GeneratedPackOrder}). */
@Mixin(PackRepository.class)
public abstract class PackRepositoryOrderMixin {
    @ModifyReturnValue(method = "rebuildSelected", at = @At("RETURN"), require = 0)
    private List<Pack> legacyconnector$generatedAboveMods(List<Pack> selected) {
        return GeneratedPackOrder.aboveMods(selected, Pack::getId);
    }
}
