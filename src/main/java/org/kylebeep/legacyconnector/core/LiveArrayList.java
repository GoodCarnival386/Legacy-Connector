package org.kylebeep.legacyconnector.core;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.ListIterator;
import java.util.NoSuchElementException;
import java.util.Spliterator;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * An {@link ArrayList} (mods cast what the old game made one) whose entries mirror a store of the layer. Every read first takes over what was
 * registered another way ({@link #fresh}), and every way to change an ArrayList ends in one of the five changes a subclass writes through:
 * {@code add(e)}, {@code add(i, e)}, {@code set}, {@code remove(i)} and {@code sort}. ArrayList itself works on its elements directly in
 * {@code removeAll}, {@code removeIf}, its iterators and sublists, and would leave the store behind.
 *
 * <p>A walk takes its count of changes after the refresh: one that started on a list out of date failed at its first step with a
 * ConcurrentModificationException (Mekanism's {@code getRecipeList().removeAll(recipes)}). What is registered during a walk ends it with one, as in
 * the old game.</p>
 */
public abstract class LiveArrayList<E> extends ArrayList<E> {
    /** Brings the entries in line with the store; changes nothing when they are. */
    protected abstract void fresh();

    @Override public abstract boolean add(E e);

    @Override public abstract void add(int index, E e);

    @Override public abstract E set(int index, E e);

    @Override public abstract E remove(int index);

    @Override public abstract void sort(Comparator<? super E> c);

    // the mirrored entries themselves, for the subclass

    protected final int rawSize() {
        return super.size();
    }

    protected final E rawGet(int index) {
        return super.get(index);
    }

    protected final void rawAdd(int index, E e) {
        super.add(index, e);
    }

    protected final E rawSet(int index, E e) {
        return super.set(index, e);
    }

    protected final E rawRemove(int index) {
        return super.remove(index);
    }

    protected final void rawSort(Comparator<? super E> c) {
        super.sort(c);
    }

    protected final void rawReplace(Collection<? extends E> all) {
        super.clear();
        super.addAll(all);
    }

    // reads

    @Override
    public int size() {
        fresh();
        return super.size();
    }

    @Override
    public boolean isEmpty() {
        return size() == 0;
    }

    @Override
    public E get(int index) {
        fresh();
        return super.get(index);
    }

    @Override
    public int indexOf(Object o) {
        fresh();
        return super.indexOf(o);
    }

    @Override
    public int lastIndexOf(Object o) {
        fresh();
        return super.lastIndexOf(o);
    }

    @Override
    public boolean contains(Object o) {
        return indexOf(o) >= 0;
    }

    @Override
    public Object[] toArray() {
        fresh();
        return super.toArray();
    }

    @Override
    public <T> T[] toArray(T[] a) {
        fresh();
        return super.toArray(a);
    }

    @Override
    public void forEach(Consumer<? super E> action) {
        fresh();
        super.forEach(action);
    }

    @Override
    public Spliterator<E> spliterator() {
        fresh();
        return super.spliterator();
    }

    @Override
    public boolean equals(Object o) {
        fresh();
        return super.equals(o);
    }

    @Override
    public int hashCode() {
        fresh();
        return super.hashCode();
    }

    @Override
    public E getFirst() {
        fresh();
        return super.getFirst();
    }

    @Override
    public E getLast() {
        fresh();
        return super.getLast();
    }

    /** A copy is a plain list: what a mod does to it stays there. */
    @Override
    public Object clone() {
        return new ArrayList<>(this);
    }

    // changes

    @Override
    public boolean remove(Object o) {
        int i = indexOf(o);
        if (i < 0) return false;
        remove(i);
        return true;
    }

    @Override
    public E removeFirst() {
        if (isEmpty()) throw new NoSuchElementException();
        return remove(0);
    }

    @Override
    public E removeLast() {
        if (isEmpty()) throw new NoSuchElementException();
        return remove(size() - 1);
    }

    @Override
    public void addFirst(E e) {
        add(0, e);
    }

    @Override
    public void addLast(E e) {
        add(e);
    }

    @SuppressWarnings("unchecked")
    @Override
    public boolean addAll(Collection<? extends E> c) {
        Object[] all = c.toArray();
        for (Object o : all) add((E) o);
        return all.length > 0;
    }

    @SuppressWarnings("unchecked")
    @Override
    public boolean addAll(int index, Collection<? extends E> c) {
        Object[] all = c.toArray();
        for (Object o : all) add(index++, (E) o);
        return all.length > 0;
    }

    /** As ArrayList: the filter sees every entry once, in order, before the first one goes. */
    @Override
    public boolean removeIf(Predicate<? super E> filter) {
        fresh();
        return removeIf(filter, 0, super.size());
    }

    private boolean removeIf(Predicate<? super E> filter, int from, int to) {
        int expected = modCount;
        var gone = new java.util.BitSet();
        for (int i = from; i < to; i++) if (filter.test(super.get(i))) gone.set(i);
        if (modCount != expected) throw new ConcurrentModificationException();
        for (int i = gone.length() - 1; i >= 0; i = gone.previousSetBit(i - 1)) remove(i);
        return !gone.isEmpty();
    }

    @Override
    public boolean removeAll(Collection<?> c) {
        java.util.Objects.requireNonNull(c);
        return removeIf(c::contains);
    }

    @Override
    public boolean retainAll(Collection<?> c) {
        java.util.Objects.requireNonNull(c);
        return removeIf(o -> !c.contains(o));
    }

    @Override
    public void clear() {
        removeRange(0, size());
    }

    @Override
    protected void removeRange(int from, int to) {
        for (int i = to - 1; i >= from; i--) remove(i);
    }

    @Override
    public void replaceAll(UnaryOperator<E> op) {
        for (int i = 0; i < size(); i++) set(i, op.apply(get(i)));
    }

    // walks

    @Override
    public java.util.Iterator<E> iterator() {
        return listIterator(0);
    }

    @Override
    public ListIterator<E> listIterator() {
        return listIterator(0);
    }

    @Override
    public ListIterator<E> listIterator(int index) {
        if (index < 0 || index > size()) throw new IndexOutOfBoundsException("Index: " + index);
        return new Walk(index);
    }

    /** ArrayList's iterator, over the list's own changes: the cursor steps back after a removal, one that removed nothing moves on. */
    private final class Walk implements ListIterator<E> {
        private int cursor;
        private int last = -1;
        private int expected = modCount; // the list is fresh here

        Walk(int index) {
            cursor = index;
        }

        private void check() {
            fresh();
            if (modCount != expected) throw new ConcurrentModificationException();
        }

        private int checkedLast() {
            if (last < 0) throw new IllegalStateException();
            check();
            return last;
        }

        /** After a change of this walk's own. */
        private void changed() {
            fresh();
            expected = modCount;
        }

        @Override
        public boolean hasNext() {
            return cursor != size();
        }

        @Override
        public E next() {
            check();
            if (cursor >= rawSize()) throw new NoSuchElementException();
            last = cursor;
            return rawGet(cursor++);
        }

        @Override
        public boolean hasPrevious() {
            return cursor != 0;
        }

        @Override
        public E previous() {
            check();
            if (cursor <= 0) throw new NoSuchElementException();
            last = --cursor;
            return rawGet(cursor);
        }

        @Override
        public int nextIndex() {
            return cursor;
        }

        @Override
        public int previousIndex() {
            return cursor - 1;
        }

        @Override
        public void remove() {
            int at = checkedLast(), before = rawSize();
            LiveArrayList.this.remove(at);
            changed();
            if (rawSize() < before) cursor = at;
            last = -1;
        }

        @Override
        public void set(E e) {
            LiveArrayList.this.set(checkedLast(), e);
            changed();
        }

        @Override
        public void add(E e) {
            check();
            int before = rawSize();
            LiveArrayList.this.add(cursor, e);
            changed();
            if (rawSize() > before) cursor++;
            last = -1;
        }
    }

    @Override
    public List<E> subList(int from, int to) {
        if (from < 0 || to > size()) throw new IndexOutOfBoundsException("fromIndex: " + from + ", toIndex: " + to);
        if (from > to) throw new IllegalArgumentException("fromIndex(" + from + ") > toIndex(" + to + ")");
        return new Part(from, to - from);
    }

    /** A sublist; its own sublists, walks and bulk changes are AbstractList's, which use these methods only. */
    private final class Part extends AbstractList<E> {
        private final int from;
        private int size;

        Part(int from, int size) {
            this.from = from;
            this.size = size;
            modCount = LiveArrayList.this.modCount;
        }

        private void check() {
            fresh();
            if (modCount != LiveArrayList.this.modCount) throw new ConcurrentModificationException();
        }

        private void changed(int before) {
            fresh();
            size += rawSize() - before;
            modCount = LiveArrayList.this.modCount;
        }

        @Override
        public int size() {
            check();
            return size;
        }

        @Override
        public E get(int index) {
            check();
            java.util.Objects.checkIndex(index, size);
            return rawGet(from + index);
        }

        @Override
        public E set(int index, E e) {
            check();
            java.util.Objects.checkIndex(index, size);
            int before = rawSize();
            E old = LiveArrayList.this.set(from + index, e);
            changed(before);
            return old;
        }

        @Override
        public void add(int index, E e) {
            check();
            java.util.Objects.checkIndex(index, size + 1);
            int before = rawSize();
            LiveArrayList.this.add(from + index, e);
            changed(before);
        }

        @Override
        public E remove(int index) {
            check();
            java.util.Objects.checkIndex(index, size);
            int before = rawSize();
            E old = LiveArrayList.this.remove(from + index);
            changed(before);
            return old;
        }
    }
}
