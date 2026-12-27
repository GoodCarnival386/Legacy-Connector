package org.kylebeep.legacyconnector.mixin;

import net.minecraft.server.ServerScoreboard;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.kylebeep.legacyconnector.core.entity.NamedTeams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A hosted mob leaves a team it only names (see {@link NamedTeams}); the server's scoreboard then has nothing to tell its players either. */
@Mixin({Scoreboard.class, ServerScoreboard.class})
abstract class ScoreboardNamedTeamMixin {
    @Inject(method = "removePlayerFromTeam(Ljava/lang/String;Lnet/minecraft/world/scores/PlayerTeam;)V", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$onlyNamed(String name, PlayerTeam team, CallbackInfo ci) {
        if (NamedTeams.onlyNamed((Scoreboard) (Object) this, name, team)) ci.cancel();
    }
}
