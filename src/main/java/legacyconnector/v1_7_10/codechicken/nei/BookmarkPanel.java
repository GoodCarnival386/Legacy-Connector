package legacyconnector.v1_7_10.codechicken.nei;

import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.bookmark.SortableGroup;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** The bookmarks of the later NEI. The recipe viewer keeps its own and lets no other mod add to them: groups mods want to add are refused. */
public class BookmarkPanel extends Widget {
    public enum BookmarkViewMode {
        DEFAULT, TODO_LIST
    }

    public ItemStack draggedStack;
    /** The group being dragged: never one here. */
    public SortableGroup sortableGroup;
    private final ItemsGrid<Object, Object> grid = new ItemsGrid<>();

    public ItemsGrid getGrid() {
        return grid;
    }

    /** Whether the group was added. */
    public boolean addGroup(List<?> items, BookmarkViewMode mode, boolean collapsed) {
        return false;
    }

    @Override
    public boolean contains(int px, int py) {
        return false;
    }
}
