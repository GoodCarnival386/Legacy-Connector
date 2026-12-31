package org.kylebeep.legacyconnector.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.kylebeep.legacyconnector.v1_20_1.migrate.FakePlayers1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An old mod's fake player sits down as a player does ({@link FakePlayers1201}); NeoForge's own refusal stays for all others. */
@Mixin(FakePlayer.class)
public abstract class FakePlayerSeats1201Mixin extends ServerPlayer implements FakePlayers1201.Seated {
    @Unique
    private boolean legacyconnector$ofOldMod;

    private FakePlayerSeats1201Mixin(MinecraftServer server, ServerLevel level, GameProfile profile, ClientInformation information) {
        super(server, level, profile, information);
    }

    @Override
    public void legacyconnector$ofOldMod() {
        this.legacyconnector$ofOldMod = true;
    }

    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$sit(Entity vehicle, boolean force, CallbackInfoReturnable<Boolean> cir) {
        if (this.legacyconnector$ofOldMod || FakePlayers1201.oldClass(this.getClass())) cir.setReturnValue(super.startRiding(vehicle, force));
    }
}
