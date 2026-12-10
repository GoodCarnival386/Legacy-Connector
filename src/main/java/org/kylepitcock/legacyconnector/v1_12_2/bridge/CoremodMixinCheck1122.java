package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Development check for the coremod hook mixins of 1.12.2: the hook mixins inject with {@code require = 0} (a pack without the mods must not fail), so a
 * mixin that no longer matches its target is silent. This looks for the merged handler methods ({@code legacyconnector$coremod...}) in the target classes
 * and reports the ones that are missing. Runs in the client smoke test and the server probe.
 */
public final class CoremodMixinCheck1122 {
    private static final String[] COMMON = {
        "net.minecraft.world.level.SignalGetter=legacyconnector$coremodRedstonePower,legacyconnector$coremodStrongPower",
        "net.minecraft.world.entity.monster.Slime=legacyconnector$coremodSlimeChunk",
        "net.minecraft.world.entity.LivingEntity=legacyconnector$coremodSlipperiness,legacyconnector$coremodElytraFlag,legacyconnector$coremodElytraStack,legacyconnector$coremodElytraUpdate,legacyconnector$coremodTeleportStart,legacyconnector$coremodTeleportEnd,legacyconnector$coremodTeleportAllowed,legacyconnector$coremodItemUseFinished,legacyconnector$coremodArmorPieceHidden",
        "net.minecraft.world.entity.player.Inventory=legacyconnector$coremodPlayerDrops",
        "net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer=legacyconnector$coremodTreeGround",
        "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase=legacyconnector$coremodCollision,legacyconnector$coremodHardness",
        "net.minecraft.world.level.block.entity.BeaconBlockEntity=legacyconnector$coremodBeaconEffects",
        "net.minecraft.world.item.ItemStack=legacyconnector$coremodStackComponent",
        "net.minecraft.world.item.BannerItem=legacyconnector$coremodBannerTooltipLayers",
        "net.neoforged.neoforge.common.extensions.IItemExtension=legacyconnector$coremodEnchantmentFits",
        "net.minecraft.world.entity.Entity=legacyconnector$coremodGravityConstant1122,legacyconnector$coremodRunningParticles,legacyconnector$coremodInsideBlock",
        "net.minecraft.world.entity.item.ItemEntity=legacyconnector$coremodItemGravityApplied,legacyconnector$coremodItemEntityHurt",
        "net.minecraft.world.level.block.FireBlock=legacyconnector$coremodFireTick",
        "net.minecraft.world.entity.ai.goal.SwellGoal=legacyconnector$coremodCreeperSwells,legacyconnector$coremodCreeperTarget",
        "net.minecraft.world.entity.decoration.ItemFrame=legacyconnector$coremodItemFrameUsed",
        "net.minecraft.world.level.biome.Biome=legacyconnector$coremodFreezes,legacyconnector$coremodSnows",
        "net.minecraft.world.level.Level=legacyconnector$coremodRainsInBiome,legacyconnector$coremodBlockChanged",
        "net.minecraft.world.entity.ai.goal.EatBlockGoal=legacyconnector$coremodEatAllowed",
        "net.minecraft.world.entity.ai.behavior.HarvestFarmland=legacyconnector$coremodFarmAllowed",
        "net.minecraft.world.entity.animal.Rabbit$RaidGardenGoal=legacyconnector$coremodRaidAllowed",
        "net.minecraft.world.entity.monster.EnderMan$EndermanTakeBlockGoal=legacyconnector$coremodTakeAllowed",
        "net.minecraft.world.item.ShovelItem=legacyconnector$coremodPathAllowed",
        "net.minecraft.server.level.ServerLevel=legacyconnector$coremodRandomTick",
        "net.minecraft.world.entity.player.Player=legacyconnector$coremodElytraStart,legacyconnector$coremodPlayerNoClip,legacyconnector$coremodContainerKept",
        "net.minecraft.world.item.enchantment.EnchantmentHelper=legacyconnector$coremodPostAttack",
        "net.minecraft.world.effect.MobEffectInstance=legacyconnector$coremodEffectParticles",
        "net.minecraft.world.entity.ai.goal.TemptGoal=legacyconnector$coremodTempts",
        "net.minecraft.world.inventory.AnvilMenu=legacyconnector$coremodAnvilMaxLevel",
        "net.minecraft.world.entity.Mob=legacyconnector$coremodPickupStart,legacyconnector$coremodPickupKeepsDespawn",
        "net.minecraft.world.food.FoodData=legacyconnector$coremodNaturalRegeneration",
        "net.minecraft.server.players.PlayerList=legacyconnector$coremodWorldInfoSent,legacyconnector$coremodOpAdded,legacyconnector$coremodOpRemoved",
        "net.minecraft.server.level.ServerPlayer=legacyconnector$coremodPlayerUpdateStart,legacyconnector$coremodPlayerUpdateEnd",
        "net.minecraft.world.item.BlockItem=legacyconnector$coremodMayPlace",
        "net.minecraft.world.entity.projectile.ThrownPotion=legacyconnector$coremodSplashInstant,legacyconnector$coremodSplashEffect",
    };
    private static final String[] CLIENT = {
        "net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer=legacyconnector$coremodArmorHidden",
        "net.minecraft.client.renderer.entity.EntityRenderDispatcher=legacyconnector$coremodFlame",
        "net.minecraft.client.renderer.entity.layers.ParrotOnShoulderLayer=legacyconnector$coremodShoulderTag,legacyconnector$coremodShoulderTagEnd",
        "net.minecraft.client.renderer.entity.ParrotRenderer=legacyconnector$coremodShoulderTexture",
        "net.minecraft.client.renderer.LevelRenderer=legacyconnector$coremodRainParticles,legacyconnector$coremodRainRendered",
        "net.minecraft.client.player.LocalPlayer=legacyconnector$coremodClientElytra",
    };

    private CoremodMixinCheck1122() {}

    /** Missing handlers by target class (empty when every mixin applied); {@code client} adds the client classes. */
    public static Map<String, List<String>> missing(boolean client) {
        Map<String, List<String>> out = new TreeMap<>();
        check(COMMON, out);
        if (client) check(CLIENT, out);
        return out;
    }

    private static void check(String[] entries, Map<String, List<String>> out) {
        for (String entry : entries) {
            String[] parts = entry.split("=");
            List<String> names = new ArrayList<>(List.of(parts[1].split(",")));
            try {
                Class<?> target = Class.forName(parts[0], false, CoremodMixinCheck1122.class.getClassLoader());
                for (var method : target.getDeclaredMethods()) names.removeIf(n -> method.getName().contains(n)); // Mixin may prefix a handler ("handler$...$name")
            } catch (ClassNotFoundException | LinkageError e) {
                names.add("(class not loadable: " + e.getClass().getSimpleName() + ")");
            }
            if (!names.isEmpty()) out.put(parts[0], names);
        }
    }

    public static String report(boolean client) {
        Map<String, List<String>> missing = missing(client);
        return missing.isEmpty() ? "all coremod mixins (rounds 5 and 6) applied" : "coremod mixin handlers missing: " + missing;
    }
}
