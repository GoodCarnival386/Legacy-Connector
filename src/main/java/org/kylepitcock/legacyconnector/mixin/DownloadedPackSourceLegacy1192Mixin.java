package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.server.DownloadedPackSource;
import net.minecraft.client.resources.server.PackReloadConfig;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import org.kylepitcock.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.ProbeClientGaps1192;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.ServerPack1192;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DownloadedPackSource.class)
public abstract class DownloadedPackSourceLegacy1192Mixin {
    @Shadow
    @Final
    Minecraft minecraft;
    @Shadow
    private PackSource packType;

    @Inject(method = "startReload", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;reloadResourcePacks()Ljava/util/concurrent/CompletableFuture;"))
    private void legacyconnector$setServerPack(CallbackInfo ci, @Local(ordinal = 0) List<PackReloadConfig.IdAndPath> paths, @Local(ordinal = 1) List<Pack> packs) {
        // the class must be prepared before the question is final
        ProbeClientGaps1192.clientPackSource(this.minecraft);
        if (LegacyHookTargets.hooked("net/minecraft/client/resources/ClientPackSource", "setServerPack",
                "(Ljava/io/File;Lnet/minecraft/server/packs/repository/PackSource;)Ljava/util/concurrent/CompletableFuture;"))
            ServerPack1192.use(this.minecraft, paths, packs, this.packType);
    }
}
