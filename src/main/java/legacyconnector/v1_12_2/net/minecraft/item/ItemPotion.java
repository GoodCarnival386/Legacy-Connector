package legacyconnector.v1_12_2.net.minecraft.item;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionType;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;

/**
 * 1.12.2's potion item: one item, the potion type in the stack's "Potion" tag (water by default). Drinking is the modern potion's (the
 * vanilla item is the modern one); mods read and make potion stacks through this class and {@link PotionUtils}.
 */
public class ItemPotion extends Item {
    public ItemPotion() {
        setMaxStackSize(1);
        setCreativeTab(CreativeTabs.BREWING);
    }

    /** 1.8: whether a potion's metadata is a splash potion's. */
    public static boolean isSplash(int metadata) {
        return (metadata & 16384) != 0;
    }

    /** 1.8, client only: the liquid's colour for a potion's metadata. */
    public int getColorFromDamage(int metadata) {
        List<legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect> effects = org.kylebeep.legacyconnector.v1_8_9.bridge.Redirects189.potionEffects(metadata, false);
        return PotionUtils.getPotionColorFromEffectList(effects == null ? List.of() : effects);
    }

    @Override
    public ItemStack getDefaultInstance() {
        return PotionUtils.addPotionToItemStack(super.getDefaultInstance(), PotionType.mcc$vanilla("water"));
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.DRINK;
    }

    /** The name of the potion type ("Potion of Swiftness"). */
    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return legacyconnector.v1_12_2.net.minecraft.util.text.translation.I18n
                .translateToLocal(PotionUtils.getPotionFromItem(stack).getNamePrefixed("potion.effect."));
    }

    @Override
    public void addInformation(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.world.World worldIn, List<String> tooltip,
            legacyconnector.v1_12_2.net.minecraft.client.util.ITooltipFlag flagIn) {
        PotionUtils.addPotionTooltip(stack, tooltip, 1.0F);
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return super.hasEffect(stack) || !PotionUtils.getEffectsFromStack(stack).isEmpty();
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (!isInCreativeTab(tab)) return;
        for (PotionType type : PotionType.REGISTRY) {
            if (type != PotionType.mcc$vanilla("empty")) items.add(PotionUtils.addPotionToItemStack(new ItemStack(this), type));
        }
    }

    /** A mod's potion is drunk like the game's. */
    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.ActionResult<ItemStack> onItemRightClick(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand) {
        player.setActiveHand(hand);
        return new legacyconnector.v1_12_2.net.minecraft.util.ActionResult<>(legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    /** The effects of the stack for who drank it, and the bottle back. */
    @Override
    public ItemStack onItemUseFinish(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase drinker) {
        legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player = drinker instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer p ? p : null;
        boolean creative = player != null && legacyconnector.v1_12_2.net.minecraft.entity.player.PlayerCapabilities.mcc$get$isCreativeMode(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer.mcc$get$capabilities(player));
        if (!creative) stack.shrink(1);
        if (player instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP server) {
            legacyconnector.v1_12_2.net.minecraft.advancements.CriteriaTriggers.CONSUME_ITEM.trigger(server, stack);
        }
        if (!world.isRemote) {
            for (var effect : PotionUtils.getEffectsFromStack(stack)) {
                if (effect.getPotion().isInstant()) effect.getPotion().affectEntity(player, player, drinker, effect.getAmplifier(), 1.0D);
                else drinker.addPotionEffect(new legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect(effect));
            }
        }
        if (player != null) player.addStat(legacyconnector.v1_12_2.net.minecraft.stats.StatList.getObjectUseStats(this));
        if (creative) return stack;
        if (stack.isEmpty()) return new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.GLASS_BOTTLE);
        if (player != null) legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer.mcc$get$inventory(player).addItemStackToInventory(new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.GLASS_BOTTLE));
        return stack;
    }

    /** What a click with a splash or lingering potion does. */
    legacyconnector.v1_12_2.net.minecraft.util.ActionResult<ItemStack> mcc$throw(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand, legacyconnector.v1_12_2.net.minecraft.util.SoundEvent sound, legacyconnector.v1_12_2.net.minecraft.util.SoundCategory category) {
        ItemStack held = player.getHeldItem(hand);
        ItemStack thrown = legacyconnector.v1_12_2.net.minecraft.entity.player.PlayerCapabilities.mcc$get$isCreativeMode(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer.mcc$get$capabilities(player)) ? held.copy() : held.splitStack(1);
        world.playSound(null, legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$get$posX(player), legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$get$posY(player), legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$get$posZ(player), sound, category, 0.5F,
                0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));
        if (!world.isRemote) {
            var potion = new legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityPotion(world, player, thrown);
            potion.shoot(player, legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$get$rotationPitch(player), legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$get$rotationYaw(player), -20.0F, 0.5F, 1.0F);
            world.spawnEntity(potion);
        }
        player.addStat(legacyconnector.v1_12_2.net.minecraft.stats.StatList.getObjectUseStats(this));
        return new legacyconnector.v1_12_2.net.minecraft.util.ActionResult<>(legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS, held);
    }

    /** 1.8: the first layer is the liquid in the colour of the damage, the one over it the bottle. Asked for the items of 1.8 mods only (Colors1122). */
    @Override
    public int getColorFromItemStack(ItemStack stack, int renderPass) {
        return renderPass > 0 ? 16777215 : getColorFromDamage(org.kylebeep.legacyconnector.v1_8_9.bridge.Redirects189.itemMeta(stack));
    }
}
