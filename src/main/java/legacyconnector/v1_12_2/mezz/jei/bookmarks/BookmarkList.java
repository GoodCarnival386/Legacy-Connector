package legacyconnector.v1_12_2.mezz.jei.bookmarks;

/**
 * JEI 4's bookmark list. Adding runs the viewer's own bookmark action for the ingredient (as its bookmark key does over that ingredient):
 * it is added when not bookmarked yet; false when it was already, or no viewer runs.
 */
public class BookmarkList {
    public boolean add(Object ingredient) {
        if (ingredient == null) return false;
        try {
            return org.kylebeep.legacyconnector.compat.jei.Jei1122Host.mcc$bookmark(ingredient);
        } catch (LinkageError e) {
            return false;
        }
    }
}
