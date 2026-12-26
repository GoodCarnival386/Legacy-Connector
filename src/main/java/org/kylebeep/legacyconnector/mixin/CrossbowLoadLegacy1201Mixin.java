package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Up to 1.20.4 a crossbow took each projectile through {@code CrossbowItem.loadProjectile(shooter, crossbow, ammo, further, creative)}, which split one off
 * the ammunition (or copied it) and answered whether there was one. 1.21.1 draws them like a bow does, through {@code ProjectileWeaponItem.useAmmo}. Put
 * back ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}) with the split mods wrap and 1.21.1's rules for how much is used; asked only when a
 * translated mixin hooks it, otherwise 1.21.1's draw runs.
 */
@Mixin(value = CrossbowItem.class, priority = 100)
public abstract class CrossbowLoadLegacy1201Mixin extends ProjectileWeaponItem {

    @Unique
    private static final String LEGACYCONNECTOR$LOAD =
            "(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;ZZ)Z";

    /** 0 not asked yet, 1 no translated mixin hooks the put-back, 2 one does; decided once ({@link LegacyHookTargets}). */
    @Unique
    private static byte legacyconnector$path;

    /** What {@code loadProjectile} took, in order, for the draw that asked it (client and server load on their own threads). */
    @Unique
    private static final ThreadLocal<List<ItemStack>> legacyconnector$loaded = new ThreadLocal<>();

    protected CrossbowLoadLegacy1201Mixin(Properties properties) {
        super(properties);
    }

    private static boolean loadProjectile(LivingEntity shooter, ItemStack crossbow, ItemStack ammo, boolean further, boolean creative) {
        if (ammo.isEmpty()) return false;
        ItemStack taken;
        int used = !further && !creative && shooter.level() instanceof ServerLevel level
                && !(ammo.getItem() instanceof ArrowItem arrow && arrow.isInfinite(ammo, crossbow, shooter)) ? EnchantmentHelper.processAmmoUse(level, crossbow, ammo, 1) : 0;
        if (used > ammo.getCount()) return false;
        if (used > 0) {
            taken = ammo.split(used);
            if (ammo.isEmpty() && shooter instanceof Player player) player.getInventory().removeItem(ammo);
        } else {
            taken = useAmmo(crossbow, ammo, shooter, true); // a copy nobody can pick up
        }
        List<ItemStack> loaded = legacyconnector$loaded.get();
        if (loaded != null) loaded.add(taken);
        return true;
    }

    @WrapOperation(method = "tryLoadProjectiles", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/CrossbowItem;draw(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/List;"))
    private static List<ItemStack> legacyconnector$drawOneByOne(ItemStack crossbow, ItemStack ammo, LivingEntity shooter, Operation<List<ItemStack>> original) {
        byte path = legacyconnector$path;
        if (path == 0) legacyconnector$path = path = LegacyHookTargets.hooked("net/minecraft/world/item/CrossbowItem", "loadProjectile", LEGACYCONNECTOR$LOAD) ? (byte) 2 : (byte) 1;
        if (path == 1 || ammo.isEmpty()) return original.call(crossbow, ammo, shooter);
        int count = shooter.level() instanceof ServerLevel level ? EnchantmentHelper.processProjectileCount(level, crossbow, shooter, 1) : 1;
        List<ItemStack> loaded = new ArrayList<>(count);
        ItemStack first = ammo.copy();
        legacyconnector$loaded.set(loaded);
        try {
            for (int i = 0; i < count; i++) {
                if (!loadProjectile(shooter, crossbow, i == 0 ? ammo : first.copy(), i > 0, shooter.hasInfiniteMaterials())) break;
            }
        } finally {
            legacyconnector$loaded.remove();
        }
        loaded.removeIf(ItemStack::isEmpty);
        return loaded;
    }
}
