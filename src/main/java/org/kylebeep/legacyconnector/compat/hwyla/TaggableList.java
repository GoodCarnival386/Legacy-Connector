package org.kylebeep.legacyconnector.compat.hwyla;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/** The list the providers get. A tagged line stands in the list itself; setting its tag again replaces the line where it is. */
public class TaggableList<TAG, VALUE> extends ArrayList<VALUE> implements ITaggableList<TAG, VALUE> {
    private final Map<TAG, VALUE> tags = new HashMap<>();

    @Override
    public void setTag(TAG tag, VALUE value) {
        VALUE before = tags.put(tag, value);
        int at = -1;
        for (int i = 0; before != null && at < 0 && i < size(); i++) if (get(i) == before) at = i;
        if (at < 0) add(value);
        else set(at, value);
    }

    @Override
    public VALUE removeTag(TAG tag) {
        VALUE before = tags.remove(tag);
        if (before != null) removeIf(v -> v == before);
        return before;
    }

    @Override
    public VALUE getTag(TAG tag) {
        return tags.get(tag);
    }

    @Override
    public Map<TAG, VALUE> getTags() {
        return tags;
    }

    @Override
    public void absorb(ITaggableList<TAG, VALUE> other) {
        addAll(other);
        tags.putAll(other.getTags());
    }
}
