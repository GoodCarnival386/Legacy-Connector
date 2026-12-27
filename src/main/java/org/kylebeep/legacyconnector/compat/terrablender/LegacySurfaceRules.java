package org.kylebeep.legacyconnector.compat.terrablender;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import org.kylebeep.legacyconnector.core.NativeMods;
import org.kylebeep.legacyconnector.v1_16_5.world.OverworldSurface1165;
import terrablender.api.SurfaceRuleManager;

/**
 * 1.16 biomes in the overworld lay their own surface, as in 1.16: the layer's rule {@code legacyconnector:surface_builder_1165} (the biome's own
 * 1.16 surface builder) joins the overworld's surface rules through TerraBlender's surface rule API. TerraBlender asks the rules registered for the
 * namespace of a block's biome, then the overworld's own rule; the default rules answer for {@code minecraft} biomes only. So the rule is
 * registered for the namespace of every mod that brought a builder, and in the default rules, after bedrock, for a game's biome a mod gave a
 * builder of its own. It answers only in a column a 1.16 builder laid and passes everywhere else, so vanilla's rules and other mods' rules decide
 * every other column.
 */
public final class LegacySurfaceRules {
    private static boolean registered;
    private static final Set<String> NAMESPACES = ConcurrentHashMap.newKeySet();

    private LegacySurfaceRules() {
    }

    /** From common setup (TerraBlender's API may not be touched earlier), and again before a server starts for surfaces recorded since. */
    public static synchronized void register() {
        if (!registered) {
            registered = true;
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ServerAboutToStartEvent e) -> add());
        }
        add();
    }

    private static synchronized void add() {
        for (String namespace : OverworldSurface1165.namespaces()) {
            if (!NAMESPACES.add(namespace)) continue;
            if (namespace.equals("minecraft")) continue;
            // the native build of the same mod registers the rule of its namespace itself, and a second one would replace it
            if (NativeMods.isLoaded(namespace)) continue;
            SurfaceRuleManager.addSurfaceRules(SurfaceRuleManager.RuleCategory.OVERWORLD, namespace, OverworldSurface1165.rule());
        }
        if (!NAMESPACES.isEmpty() && !defaults) {
            defaults = true;
            SurfaceRuleManager.addToDefaultSurfaceRulesAtStage(SurfaceRuleManager.RuleCategory.OVERWORLD, SurfaceRuleManager.RuleStage.AFTER_BEDROCK, 0,
                    OverworldSurface1165.builders());
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.16.5").info("1.16 biomes' own surface builders join the overworld's surface rules: {}",
                    String.join(", ", OverworldSurface1165.namespaces()));
        }
    }

    private static boolean defaults;
}
