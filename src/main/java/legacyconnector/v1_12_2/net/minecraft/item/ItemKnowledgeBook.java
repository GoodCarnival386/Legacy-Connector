package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.CraftingManager;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.IRecipe;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList;
import legacyconnector.v1_12_2.net.minecraft.stats.StatList;
import legacyconnector.v1_12_2.net.minecraft.util.ActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 knowledge book: teaches the recipes its {@code Recipes} tag names. */
public class ItemKnowledgeBook extends Item {
    private static final org.apache.logging.log4j.Logger LOGGER = org.apache.logging.log4j.LogManager.getLogger();

    public ItemKnowledgeBook() {
        setMaxStackSize(1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand handIn) {
        ItemStack itemstack = playerIn.getHeldItem(handIn);
        NBTTagCompound tag = itemstack.getTagCompound();
        if (!playerIn.mcc$get$capabilities().mcc$get$isCreativeMode()) playerIn.setHeldItem(handIn, ItemStack.EMPTY);
        if (tag == null || !tag.hasKey("Recipes", 9)) {
            LOGGER.error("Tag not valid: " + tag);
            return new ActionResult<>(EnumActionResult.FAIL, itemstack);
        }
        if (!worldIn.isRemote) {
            NBTTagList names = tag.getTagList("Recipes", 8);
            java.util.List<IRecipe> recipes = new java.util.ArrayList<>();
            for (int i = 0; i < names.tagCount(); ++i) {
                String name = names.getStringTagAt(i);
                IRecipe recipe = CraftingManager.getRecipe(new ResourceLocation(name));
                if (recipe == null) {
                    LOGGER.error("Invalid recipe: " + name);
                    return new ActionResult<>(EnumActionResult.FAIL, itemstack);
                }
                recipes.add(recipe);
            }
            playerIn.unlockRecipes(recipes);
            playerIn.addStat(StatList.getObjectUseStats(this));
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, itemstack);
    }
}
