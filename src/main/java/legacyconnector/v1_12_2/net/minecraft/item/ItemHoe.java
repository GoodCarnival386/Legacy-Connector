package legacyconnector.v1_12_2.net.minecraft.item;

public class ItemHoe extends Item {
    protected final ToolMaterial toolMaterial;

    public ItemHoe(ToolMaterial material) {
        this.toolMaterial = material;
        this.maxStackSize = 1;
        setMaxDamage(material.getMaxUses());
        // 1.12 put it in this tab unless the mod chose another
        setCreativeTab(legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs.TOOLS);
    }

    public String getMaterialName() {
        return toolMaterial.toString();
    }

    /** Tilling where the player may build, not from below: the hoe handlers are asked, then what the modern game makes of the block is set through {@link #setBlock}. */
    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult onItemUse(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
            legacyconnector.v1_12_2.net.minecraft.world.World worldIn, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos,
            legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing, float hitX, float hitY,
            float hitZ) {
        ItemStack held = mcc$held(player, hand);
        if (!player.canPlayerEdit(pos.offset(facing), facing, held)) return legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.FAIL;
        var level = worldIn.mcc$level();
        var p = player.mcc$player();
        if (level == null || p == null) return legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.PASS;
        var at = pos.mcc$modern();
        var mh = hand == legacyconnector.v1_12_2.net.minecraft.util.EnumHand.OFF_HAND ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND;
        var context = new net.minecraft.world.item.context.UseOnContext(level, p, mh, p.getItemInHand(mh), new net.minecraft.world.phys.BlockHitResult(
                new net.minecraft.world.phys.Vec3(at.getX() + hitX, at.getY() + hitY, at.getZ() + hitZ), facing.mcc$modern(), at, false));
        // the handlers first, then the face, then the block (IBlockStateExtension.getToolModifiedState in two steps)
        var state = level.getBlockState(at);
        org.kylebeep.legacyconnector.v1_12_2.entity.ForgeEvents1122.HOE_ALLOWED.remove();
        var tilled = net.neoforged.neoforge.event.EventHooks.onToolUse(state, context, net.neoforged.neoforge.common.ItemAbilities.HOE_TILL, false);
        boolean allowed = org.kylebeep.legacyconnector.v1_12_2.entity.ForgeEvents1122.HOE_ALLOWED.get() != null;
        org.kylebeep.legacyconnector.v1_12_2.entity.ForgeEvents1122.HOE_ALLOWED.remove();
        if (tilled == null) return allowed ? legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS : legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.FAIL;
        if (tilled == state) {
            if (facing == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.DOWN) return legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.PASS;
            tilled = state.getBlock().getToolModifiedState(state, context, net.neoforged.neoforge.common.ItemAbilities.HOE_TILL, false);
            if (tilled == null) return legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.PASS;
        }
        var legacy = org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122.toLegacy(tilled);
        setBlock(held, player, worldIn, pos, legacy);
        // what 1.12.2 has no word for (the properties of a modern mod's farmland) is put back, unless the hoe set something else
        var set = level.getBlockState(at);
        if (!level.isClientSide() && set != tilled && set.is(tilled.getBlock()) && set == org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122.toModern(legacy)) {
            level.setBlock(at, tilled, 11);
        }
        return legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS;
    }

    /** Sets the tilled block with the hoe's sound and wears the hoe by one. */
    protected void setBlock(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
            legacyconnector.v1_12_2.net.minecraft.world.World worldIn, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos,
            legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state) {
        worldIn.playSound(player, pos, legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ITEM_HOE_TILL,
                legacyconnector.v1_12_2.net.minecraft.util.SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (!worldIn.isRemote) {
            worldIn.setBlockState(pos, state, 11);
            stack.damageItem(1, player);
        }
    }

    @Override
    public boolean hitEntity(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase target,
            legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase attacker) {
        stack.damageItem(1, attacker);
        return true;
    }

    @Override
    public boolean isFull3D() {
        return true;
    }

    /** 1.12's hoe: no damage bonus, attack speed by material (wood -3.0 ... diamond 0.0). */
    @Override
    public com.google.common.collect.Multimap<String, legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.AttributeModifier> getItemAttributeModifiers(
            legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot equipmentSlot) {
        com.google.common.collect.Multimap<String, legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.AttributeModifier> multimap = super.getItemAttributeModifiers(equipmentSlot);
        if (equipmentSlot == legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.MAINHAND) {
            multimap.put("generic.attackDamage", new legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.AttributeModifier(ATTACK_DAMAGE_MODIFIER, "Weapon modifier", 0.0D, 0));
            multimap.put("generic.attackSpeed", new legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.AttributeModifier(ATTACK_SPEED_MODIFIER, "Weapon modifier", (double) (toolMaterial.getAttackDamage() - 3.0F), 0));
        }
        return multimap;
    }

    // A hoe mined nothing faster in this version; on 1.21.1 it is the tool of leaves, hay, moss, sculk and the like (mineable/hoe), at its material's
    // speed and wearing as it breaks them. A mod's own answer (an overridden method) stays.

    private boolean mcc$mines(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state) {
        return toolMaterial != null && ItemTool.mcc$effective("hoe", state);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state) {
        return mcc$mines(state) ? toolMaterial.getEfficiency() : super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean canHarvestBlock(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, ItemStack stack) {
        return mcc$mines(state) ? toolMaterial.getHarvestLevel() >= ItemTool.mcc$requiredLevel(state) : super.canHarvestBlock(state, stack);
    }

    @Override
    public boolean onBlockDestroyed(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.world.World worldIn, legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state,
            legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase entityLiving) {
        if (!mcc$mines(state) || state.getBlockHardness(worldIn, pos) == 0.0F) return super.onBlockDestroyed(stack, worldIn, state, pos, entityLiving);
        if (!worldIn.isRemote) stack.damageItem(1, entityLiving);
        return true;
    }
}
