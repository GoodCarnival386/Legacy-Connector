package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import java.util.Collection;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.v1_17_1.migrate.Tag1171;

/** 1.15's class {@code Tag} (an interface since 1.16, the chain's {@link Tag1171}) for a mod that extends it: a named tag without values of its own. */
public class LegacyTag1152<T> implements Tag1171.Named<T> {
    private final ResourceLocation id;

    public LegacyTag1152(ResourceLocation id) {
        this.id = id;
    }

    @Override
    public ResourceLocation getName() {
        return id;
    }

    /** 1.15's {@code Tag.getId()}. */
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public boolean contains(T value) {
        return false;
    }

    @Override
    public List<T> getValues() {
        return List.of();
    }

    /** 1.15's {@code getSource()}: the entries the tag was built from; the values stand in for them. */
    public Collection<T> getSource() {
        return getValues();
    }
}
