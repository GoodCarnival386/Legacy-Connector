package org.kylebeep.legacyconnector.compat.hwyla;

import java.util.List;
import java.util.Map;

/** Waila's list of tooltip lines, some of which can be found by a tag. */
public interface ITaggableList<TAG, VALUE> extends List<VALUE> {
    void setTag(TAG tag, VALUE value);

    VALUE removeTag(TAG tag);

    VALUE getTag(TAG tag);

    Map<TAG, VALUE> getTags();

    void absorb(ITaggableList<TAG, VALUE> other);
}
