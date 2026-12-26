package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Field;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

/**
 * {@code AttributeSupplier.instances} (opened by a mod's access transformer) as 1.20.1 code reads it: keyed by {@link Attribute}. 1.21.1 keys it by
 * {@code Holder<Attribute>}, so a mod copying another entity's attributes from the keys died with a {@code ClassCastException}.
 */
public final class AttributeViews1201 extends AbstractMap<Attribute, AttributeInstance> {
    private static volatile Field instances;

    private final Map<Holder<Attribute>, AttributeInstance> backing;

    private AttributeViews1201(Map<Holder<Attribute>, AttributeInstance> backing) {
        this.backing = backing;
    }

    @SuppressWarnings("unchecked")
    public static Map<Attribute, AttributeInstance> instances(AttributeSupplier supplier) {
        try {
            Field field = instances;
            if (field == null) {
                field = AttributeSupplier.class.getDeclaredField("instances");
                field.setAccessible(true);
                instances = field;
            }
            return new AttributeViews1201((Map<Holder<Attribute>, AttributeInstance>) field.get(supplier));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override public int size() { return backing.size(); }
    @Override public boolean containsKey(Object key) { return key instanceof Attribute a && backing.containsKey(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(a)); }
    @Override public AttributeInstance get(Object key) { return key instanceof Attribute a ? backing.get(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(a)) : null; }

    @Override
    public Set<Entry<Attribute, AttributeInstance>> entrySet() {
        return new AbstractSet<>() {
            @Override public int size() { return backing.size(); }
            @Override public Iterator<Entry<Attribute, AttributeInstance>> iterator() {
                Iterator<Entry<Holder<Attribute>, AttributeInstance>> it = backing.entrySet().iterator();
                return new Iterator<>() {
                    @Override public boolean hasNext() { return it.hasNext(); }
                    @Override public Entry<Attribute, AttributeInstance> next() {
                        Entry<Holder<Attribute>, AttributeInstance> e = it.next();
                        return new SimpleImmutableEntry<>(e.getKey().value(), e.getValue());
                    }
                };
            }
        };
    }
}
