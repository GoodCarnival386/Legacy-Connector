package org.kylebeep.legacyconnector.core.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.monster.Guardian;
import org.kylebeep.legacyconnector.util.LegacyCallers;
import org.kylebeep.legacyconnector.v1_12_2.entity.Host1122;
import org.kylebeep.legacyconnector.v1_7_10.entity.LegacyHost;
import org.kylebeep.legacyconnector.vb1_7_3.B173EntityHost;

/**
 * State numbers an entity of a mod uses for itself and 1.21.1's client keeps for its own: 21 is the guardian's beam and 63 the sniffer's digging, and the
 * client casts whatever sent them to these classes; 35 is the totem of undying. Read in the client's packet handler of 1.7.10 (every number goes to the
 * entity), 1.8.9 to 1.10.2 (all but the guardian's 21) and 1.12.2 (all but 21 and 35).
 */
public final class EntityStates {
    private EntityStates() {}

    /** True when the entity was told and the game's own handling of this number must not run. */
    public static boolean told(Entity entity, byte state) {
        if (!itsOwn(entity, state)) return false;
        if (state == 21 && entity instanceof Host1122 host && host.mcc$legacy() instanceof legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGuardian guardian) {
            BeamSound.play(guardian);
        } else {
            entity.handleEntityEvent(state);
        }
        return true;
    }

    static boolean itsOwn(Entity entity, byte state) {
        return switch (state) {
            case 21 -> !(entity instanceof Guardian);
            case 63 -> !(entity instanceof Sniffer);
            case 35 -> entity instanceof LegacyHost || entity instanceof B173EntityHost
                    || entity instanceof Host1122 host && host.mcc$legacy() != null && beforeTotems(LegacyCallers.sourceVersion(host.mcc$legacy().getClass()));
            default -> false;
        };
    }

    /** Totems came with 1.11. */
    static boolean beforeTotems(String version) {
        return version.startsWith("1.8") || version.startsWith("1.9") || version.startsWith("1.10");
    }

    private static final class BeamSound {
        static void play(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGuardian guardian) {
            legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().getSoundHandler()
                    .playSound(new legacyconnector.v1_12_2.net.minecraft.client.audio.GuardianSound(guardian));
        }
    }
}
