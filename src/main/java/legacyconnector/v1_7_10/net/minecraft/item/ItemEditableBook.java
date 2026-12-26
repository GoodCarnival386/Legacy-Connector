package legacyconnector.v1_7_10.net.minecraft.item;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A book and quill / written book: right-click opens it. */
public class ItemEditableBook extends Item {
    public ItemEditableBook(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public ItemEditableBook() {
        setMaxStackSize(1);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        player.displayGUIBook(stack);
        return stack;
    }

    /** Whether a written book's tag is valid: a title of at most 16 characters, an author and a valid page list. */
    public static boolean validBookTagContents(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
        if (!ItemWritableBook.func_150930_a(tag)) return false;
        if (!tag.hasKey("title", 8)) return false;
        return tag.getString("title").length() <= 16 && tag.hasKey("author", 8);
    }

    @Override
    public boolean getShareTag() {
        return true;
    }

    /** A written book is called by its title. */
    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        if (!mcc$vanillaShell() && stack.hasTagCompound()) {
            String title = stack.getTagCompound().getString("title");
            if (title != null && !title.isEmpty()) return title;
        }
        return super.getItemStackDisplayName(stack);
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, java.util.List list, boolean advanced) {
        if (mcc$vanillaShell()) {
            super.addInformation(stack, player, list, advanced);
            return;
        }
        if (!stack.hasTagCompound()) return;
        String author = stack.getTagCompound().getString("author");
        if (author != null && !author.isEmpty()) {
            list.add(legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting.GRAY + legacyconnector.v1_7_10.net.minecraft.util.StatCollector.translateToLocalFormatted("book.byAuthor", author));
        }
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return mcc$vanillaShell() ? super.hasEffect(stack) : true;
    }
}
