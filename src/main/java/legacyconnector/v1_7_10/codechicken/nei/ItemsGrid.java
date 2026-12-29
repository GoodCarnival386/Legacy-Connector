package legacyconnector.v1_7_10.codechicken.nei;

import java.util.ArrayList;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rectangle4i;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** The cells of a panel of the later NEI. The recipe viewer lays out its own lists and does not say where their cells are: the grid has no pages. */
public class ItemsGrid<T, M> {
    public ArrayList<ItemStack> getItems() {
        return new ArrayList<>();
    }

    public ItemStack getItem(int index) {
        return null;
    }

    public int size() {
        return 0;
    }

    public boolean isEmpty() {
        return true;
    }

    public int getPage() {
        return 0;
    }

    public void setPage(int page) {
    }

    public int getPerPage() {
        return 0;
    }

    public int getNumPages() {
        return 0;
    }

    public Rectangle4i getSlotRect(int slot) {
        return new Rectangle4i(0, 0, 0, 0);
    }
}
