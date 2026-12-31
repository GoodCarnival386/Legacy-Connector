package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentData;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList;

/** 1.12.2 enchanted book: the static helpers mods use to read and write the {@code StoredEnchantments} list. */
public class ItemEnchantedBook extends Item {
    public ItemEnchantedBook() {
        setMaxStackSize(1);
    }

    /** The stored enchantments list (compounds of {@code id} and {@code lvl}); empty when the stack has none. */
    public static NBTTagList getEnchantments(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null ? tag.getTagList("StoredEnchantments", 10) : new NBTTagList();
    }

    /** Stores the enchantment on the book; the same enchantment already stored is raised to the higher level. */
    public static void addEnchantment(ItemStack book, EnchantmentData data) {
        NBTTagList list = getEnchantments(book);
        int id = Enchantment.getEnchantmentID(data.enchantment);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound e = list.getCompoundTagAt(i);
            if (e.getShort("id") == id) {
                if (e.getShort("lvl") < data.enchantmentLevel) e.setShort("lvl", (short) data.enchantmentLevel);
                book.setTagInfo("StoredEnchantments", list);
                return;
            }
        }
        NBTTagCompound e = new NBTTagCompound();
        e.setShort("id", (short) id);
        e.setShort("lvl", (short) data.enchantmentLevel);
        list.appendTag(e);
        book.setTagInfo("StoredEnchantments", list);
    }

    @Override
    public void addInformation(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.world.World worldIn, java.util.List<String> tooltip,
            legacyconnector.v1_12_2.net.minecraft.client.util.ITooltipFlag flagIn) {
        super.addInformation(stack, worldIn, tooltip, flagIn);
        NBTTagList list = getEnchantments(stack);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound e = list.getCompoundTagAt(i);
            Enchantment enchantment = Enchantment.getEnchantmentByID(e.getShort("id"));
            if (enchantment != null) tooltip.add(enchantment.getTranslatedName(e.getShort("lvl")));
        }
    }

    /** 1.8, client only: adds a book for every level of the enchantment. */
    public void getAll(Enchantment enchantment, java.util.List<ItemStack> list) {
        for (int level = enchantment.getMinLevel(); level <= enchantment.getMaxLevel(); level++) {
            list.add(getEnchantedItemStack(new EnchantmentData(enchantment, level)));
        }
    }

    /** A book storing the enchantment. */
    public static ItemStack getEnchantedItemStack(EnchantmentData data) {
        return legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper.mcc$enchantedBook(data);
    }
}
