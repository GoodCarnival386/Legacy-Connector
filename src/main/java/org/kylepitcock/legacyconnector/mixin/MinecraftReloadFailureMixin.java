package org.kylepitcock.legacyconnector.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A failed resource reload is put on the translated mod that threw, before Minecraft drops the packs and reloads (ReloadFailure1201).
 * When the code of a translated mod or of the layer is on the failure's stack, the player's resource pack choice is kept in options.txt:
 * Minecraft still reloads this session without the packs (its own recovery), but dropping them cannot fix a failure in mod code, and the
 * packs come back on the next start instead of being lost.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftReloadFailureMixin {
    @Shadow
    @Final
    public Options options;

    @Unique
    private List<String> legacyconnector$keptPacks;
    @Unique
    private List<String> legacyconnector$keptIncompatible;

    @Inject(method = "clearResourcePacksOnError", at = @At("HEAD"))
    private void legacyconnector$reportReloadFailure(Throwable throwable, Component message, @Coerce Object cookie, CallbackInfo ci) {
        org.kylepitcock.legacyconnector.v1_20_1.ReloadFailure1201.report(throwable);
        legacyconnector$keptPacks = null;
        legacyconnector$keptIncompatible = null;
        try {
            String blamed = org.kylepitcock.legacyconnector.core.event.GuardedReloadListeners.blame(throwable);
            if (blamed != null && options != null && !options.resourcePacks.isEmpty()) {
                legacyconnector$keptPacks = new ArrayList<>(options.resourcePacks);
                legacyconnector$keptIncompatible = new ArrayList<>(options.incompatibleResourcePacks);
                org.kylepitcock.legacyconnector.v1_20_1.ReloadFailure1201.keptPacks(blamed, legacyconnector$keptPacks);
            }
        } catch (RuntimeException | LinkageError ignored) {
            // keeping the packs never changes Minecraft's own recovery
        }
    }

    @Inject(method = "clearResourcePacksOnError", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;save()V", shift = At.Shift.AFTER), require = 0)
    private void legacyconnector$keepPackChoice(Throwable throwable, Component message, @Coerce Object cookie, CallbackInfo ci) {
        List<String> packs = legacyconnector$keptPacks;
        List<String> incompatible = legacyconnector$keptIncompatible;
        legacyconnector$keptPacks = null;
        legacyconnector$keptIncompatible = null;
        if (packs == null) return;
        try {
            options.resourcePacks.clear();
            options.resourcePacks.addAll(packs);
            options.incompatibleResourcePacks.clear();
            options.incompatibleResourcePacks.addAll(incompatible);
            options.save();
        } catch (RuntimeException | LinkageError ignored) {
            // the choice stays as Minecraft left it
        }
    }
}
