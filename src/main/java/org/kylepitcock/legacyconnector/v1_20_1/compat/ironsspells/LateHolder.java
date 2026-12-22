package org.kylepitcock.legacyconnector.v1_20_1.compat.ironsspells;

import com.mojang.datafixers.util.Either;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

/**
 * The registry holder of what a mod's plain supplier answers, looked up at the first use: a weapon tier or a school made in a static initialiser names its
 * attributes with {@code () -> X.get()} before they are registered. Equal to the registry's own holder, so attribute maps find it.
 */
final class LateHolder<T> implements Holder<T> {
    private final Registry<T> registry;
    private final Supplier<? extends T> supplier;
    private Holder<T> found;

    LateHolder(Registry<T> registry, Supplier<? extends T> supplier) {
        this.registry = registry;
        this.supplier = supplier;
    }

    private Holder<T> holder() {
        Holder<T> h = found;
        if (h == null) {
            T value = supplier.get();
            if (value == null) throw new IllegalStateException("A supplier given for an entry of " + registry.key().location() + " answered nothing");
            found = h = registry.wrapAsHolder(value);
        }
        return h;
    }

    @Override
    public T value() {
        return holder().value();
    }

    @Override
    public boolean isBound() {
        return holder().isBound();
    }

    @Override
    public boolean is(ResourceLocation id) {
        return holder().is(id);
    }

    @Override
    public boolean is(ResourceKey<T> key) {
        return holder().is(key);
    }

    @Override
    public boolean is(Predicate<ResourceKey<T>> test) {
        return holder().is(test);
    }

    @Override
    public boolean is(TagKey<T> tag) {
        return holder().is(tag);
    }

    @Override
    @Deprecated
    public boolean is(Holder<T> other) {
        return holder().is(other);
    }

    @Override
    public Stream<TagKey<T>> tags() {
        return holder().tags();
    }

    @Override
    public Either<ResourceKey<T>, T> unwrap() {
        return holder().unwrap();
    }

    @Override
    public Optional<ResourceKey<T>> unwrapKey() {
        return holder().unwrapKey();
    }

    @Override
    public Kind kind() {
        return holder().kind();
    }

    @Override
    public boolean canSerializeIn(HolderOwner<T> owner) {
        return holder().canSerializeIn(owner);
    }

    @Override
    public Holder<T> getDelegate() {
        return holder().getDelegate();
    }

    @Override
    public ResourceKey<T> getKey() {
        return holder().getKey();
    }

    @Override
    public boolean equals(Object other) {
        return other == this || holder().equals(other instanceof LateHolder<?> late ? late.holder() : other);
    }

    @Override
    public int hashCode() {
        return holder().hashCode();
    }

    @Override
    public String toString() {
        return found == null ? "LateHolder[" + registry.key().location() + "]" : found.toString();
    }
}
