package org.kylebeep.legacyconnector.mixin;

import java.util.function.Consumer;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import net.minecraft.server.packs.repository.Pack;
import org.kylebeep.legacyconnector.v1_19_2.migrate.FolderSource1192;
import org.kylebeep.legacyconnector.v1_19_2.migrate.PackConstructor1192;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Packs1192;
import org.kylebeep.legacyconnector.v1_19_2.migrate.RepositorySource1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The game's folder source in 1.18.2's shape too, so a mod's {@code instanceof FolderRepositorySource} on a source of the old type holds ({@code Packs1192}),
 * and a mod's subclass that overrides the old two-argument {@code loadPacks} is asked for its packs through it.
 */
@Mixin(FolderRepositorySource.class)
public abstract class FolderSourceLegacy1192Mixin implements RepositorySource1192 {
    /** Set while the old shape runs the game's own body (a subclass's {@code super.loadPacks(consumer, constructor)}). */
    @Unique
    private boolean legacyconnector$gameBody;

    @Shadow
    public abstract void loadPacks(Consumer<Pack> consumer);

    @Override
    public void loadPacks(Consumer<Pack> consumer, PackConstructor1192 constructor) {
        boolean before = legacyconnector$gameBody;
        legacyconnector$gameBody = true;
        try {
            loadPacks(consumer);
        } finally {
            legacyconnector$gameBody = before;
        }
    }

    @Inject(method = "loadPacks(Ljava/util/function/Consumer;)V", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$oldShape(Consumer<Pack> consumer, CallbackInfo ci) {
        if (legacyconnector$gameBody || !FolderSource1192.overridesOldShape(getClass())) return;
        loadPacks(Packs1192.skipNull(consumer), PackConstructor1192.DEFAULT);
        ci.cancel();
    }
}
