package legacyconnector.v1_7_10.codechicken.nei.bookmark;

import java.util.List;

/** A group of bookmarks while the player drags it. The recipe viewer's bookmarks are its own, so there is never one. */
public class SortableGroup {
    public List<Object> getBookmarkItems() {
        return List.of();
    }
}
