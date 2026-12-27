package legacyconnector.v1_7_10.net.minecraft.inventory;

import legacyconnector.v1_7_10.cpw.mods.fml.common.FMLCommonHandler;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemHoe;
import legacyconnector.v1_7_10.net.minecraft.item.ItemPickaxe;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.item.ItemSword;
import legacyconnector.v1_7_10.net.minecraft.stats.AchievementList;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_7_10.net.minecraftforge.event.entity.player.PlayerDestroyItemEvent;

/**
 * The result slot of a crafting grid: taking the result uses up one of each ingredient (leaving container items such as
 * buckets behind), fires the FML crafting event and counts the achievements of crafting.
 */
public class SlotCrafting extends Slot {
    private final IInventory craftMatrix;
    private final EntityPlayer thePlayer;
    private int amountCrafted;

    public SlotCrafting(EntityPlayer player, IInventory craftingInventory, IInventory outputInventory, int index, int x, int y) {
        super(outputInventory, index, x, y);
        this.thePlayer = player;
        this.craftMatrix = craftingInventory;
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        return false;
    }

    @Override
    public ItemStack decrStackSize(int amount) {
        if (getHasStack()) amountCrafted += Math.min(amount, ItemStack.mcc$get$stackSize(getStack()));
        return super.decrStackSize(amount);
    }

    @Override
    protected void onCrafting(ItemStack stack, int amount) {
        amountCrafted += amount;
        onCrafting(stack);
    }

    @Override
    protected void onCrafting(ItemStack stack) {
        stack.onCrafting(legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$worldObj(thePlayer), thePlayer, amountCrafted);
        amountCrafted = 0;
        var item = stack.getItem();
        if (item == Item.getItemFromBlock(Blocks.crafting_table)) thePlayer.addStat(AchievementList.buildWorkBench, 1);
        if (item instanceof ItemPickaxe) thePlayer.addStat(AchievementList.buildPickaxe, 1);
        if (item == Item.getItemFromBlock(Blocks.furnace)) thePlayer.addStat(AchievementList.buildFurnace, 1);
        if (item instanceof ItemHoe) thePlayer.addStat(AchievementList.buildHoe, 1);
        if (item == Items.bread) thePlayer.addStat(AchievementList.makeBread, 1);
        if (item == Items.cake) thePlayer.addStat(AchievementList.bakeCake, 1);
        if (item instanceof ItemPickaxe pickaxe && pickaxe.func_150913_i() != Item.ToolMaterial.WOOD) thePlayer.addStat(AchievementList.buildBetterPickaxe, 1);
        if (item instanceof ItemSword) thePlayer.addStat(AchievementList.buildSword, 1);
        if (item == Item.getItemFromBlock(Blocks.enchanting_table)) thePlayer.addStat(AchievementList.enchantments, 1);
        if (item == Item.getItemFromBlock(Blocks.bookshelf)) thePlayer.addStat(AchievementList.bookcase, 1);
    }

    @Override
    public void onPickupFromSlot(EntityPlayer player, ItemStack stack) {
        FMLCommonHandler.instance().firePlayerCraftingEvent(player, stack, craftMatrix);
        onCrafting(stack);
        for (int i = 0; i < craftMatrix.getSizeInventory(); ++i) {
            ItemStack ingredient = craftMatrix.getStackInSlot(i);
            if (ingredient == null) continue;
            craftMatrix.decrStackSize(i, 1);
            if (ingredient.getItem().hasContainerItem(ingredient)) {
                ingredient.mcc$resetWear();
                ItemStack container = ingredient.getItem().getContainerItem(ingredient);
                if (container != null && container.mcc$brokenByCrafting()) {
                    MinecraftForge.EVENT_BUS.post(new PlayerDestroyItemEvent(thePlayer, container));
                    continue;
                }
                if (!ingredient.getItem().doesContainerItemLeaveCraftingGrid(ingredient) || !thePlayer.inventory.addItemStackToInventory(container)) {
                    if (craftMatrix.getStackInSlot(i) == null) craftMatrix.setInventorySlotContents(i, container);
                    else thePlayer.dropPlayerItemWithRandomChoice(container, false);
                }
            }
        }
    }
}
