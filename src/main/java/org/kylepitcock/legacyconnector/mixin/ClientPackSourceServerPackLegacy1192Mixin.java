package org.kylepitcock.legacyconnector.mixin;

import java.io.File;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.server.packs.repository.PackSource;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.ServerPack1192;
import org.spongepowered.asm.mixin.Mixin;

/** Puts back {@code ClientPackSource.setServerPack} for mods' hooks ({@link ServerPack1192}). */
@Mixin(value = ClientPackSource.class, priority = 100)
public abstract class ClientPackSourceServerPackLegacy1192Mixin implements ServerPack1192.Host {
    @Override
    public CompletableFuture<Void> setServerPack(File file, PackSource source) {
        return ServerPack1192.reload(Minecraft.getInstance());
    }
}
