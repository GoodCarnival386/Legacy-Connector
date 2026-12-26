package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * A legacy event that mods subscribe to and nothing posts links and does nothing. Each row names an event, what posts it for the game's own
 * actions and the text that must be there.
 */
class LegacyEventSourcesTest {
    private static final String ORG = "src/main/java/org/kylebeep/legacyconnector/";
    private static final String SHIM = "src/main/java/legacyconnector/";

    private record Source(String file, String... texts) {
    }

    private static final List<Source> SOURCES = List.of(
            new Source(SHIM + "v1_7_10/net/minecraft/world/World.java", "provider.isBlockHighHumidity(x, y, z)"),
            new Source(ORG + "v1_12_2/client/ClientEvents1122.java", "new RenderTooltipEvent.PostBackground(", "new RenderTooltipEvent.PostText(",
                    "Tooltips1165.activate()"),
            new Source(ORG + "v1_12_2/bridge/WorldEvents1122.java", "new BlockEvent.MultiPlaceEvent(", "new BlockEvent.CreateFluidSourceEvent(",
                    "new BlockEvent.PortalSpawnEvent(", "event.entity.ProjectileImpactEvent e)"),
            new Source(ORG + "v1_12_2/entity/ProjectileEvents1122.java", "new ProjectileImpactEvent.Fireball("),
            new Source(ORG + "v1_7_10/bridge/EventBridge1710.java", "new BlockEvent.MultiPlaceEvent("),
            new Source(ORG + "mixin/mixinextras/ZombieSummonAidLegacyMixin.java", "ZombieAid1710.ask(", "ZombieAid1122.ask("),
            new Source(ORG + "v1_7_10/bridge/PotionBridge.java", "potion.affectEntity(", "potion.applyAttributesModifiersToEntity(", "potion.removeAttributesModifiersFromEntity("),
            new Source(ORG + "v1_7_10/entity/HostForwards1710.java", "legacy.func_145774_a(", "legacy.getExplosionResistance("),
            new Source(ORG + "v1_7_10/entity/LegacyMobHost.java", "l.mcc$turnBody("),
            new Source(ORG + "v1_12_2/entity/MobHost1122.java", "l.mcc$turnBody(", "l.mcc$playHurtSound("),
            new Source(ORG + "v1_7_10/entity/LegacyMobHost.java", "HostForwards1710.invulnerable(legacy)", "HostForwards1710.inRenderRange("),
            new Source(ORG + "v1_12_2/entity/MobHost1122.java", "legacy.isInRangeToRenderDist("),
            new Source(SHIM + "v1_12_2/net/minecraftforge/common/ISpecialArmor.java", "armor.handleUnblockableDamage("),
            new Source(ORG + "v1_12_2/adapter/Legacy1122BlockCore.java", "legacy.isStickyBlock("),
            new Source(SHIM + "v1_12_2/net/minecraftforge/fluids/FluidRegistry.java", "post(new FluidRegisterEvent("));

    @Test
    void theEventsAreStillPosted() throws IOException {
        List<String> missing = new ArrayList<>();
        for (Source source : SOURCES) {
            String code = Files.readString(Path.of(source.file()), StandardCharsets.UTF_8);
            for (String text : source.texts()) {
                if (!code.contains(text)) missing.add(source.file() + ": " + text);
            }
        }
        assertTrue(missing.isEmpty(), "no longer posted: " + missing);
    }
}
