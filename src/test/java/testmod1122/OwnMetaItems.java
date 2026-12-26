package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** Items of a mod that answer a stack's metadata themselves. */
public final class OwnMetaItems {
    private OwnMetaItems() {}

    /** Keeps its subtype in the tag. */
    public static class InTag extends Item {
        @Override
        public int getMetadata(ItemStack stack) {
            return stack.hasTagCompound() ? stack.getTagCompound().getInteger("kind") : 0;
        }
    }

    /** Asks the stack again from its own answer. */
    public static class AskingAgain extends Item {
        @Override
        public int getMetadata(ItemStack stack) {
            return stack.getMetadata() + 100;
        }
    }

    /** Asks the class above, whose answer is the stored value. */
    public static class Above extends Item {
        @Override
        public int getMetadata(ItemStack stack) {
            return super.getMetadata(stack) * 2;
        }
    }

    /** Two subtypes, listed by the item itself. */
    public static class TwoKinds extends Item {
        @Override
        public void getSubItems(legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs tab,
                legacyconnector.v1_12_2.net.minecraft.util.NonNullList<ItemStack> items) {
            items.add(new ItemStack(this, 1, 0));
            items.add(new ItemStack(this, 1, 1));
        }
    }
}
