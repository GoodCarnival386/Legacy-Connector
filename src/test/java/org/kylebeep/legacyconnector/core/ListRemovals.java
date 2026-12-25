package org.kylebeep.legacyconnector.core;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** The ways mods take entries out of an ArrayList, to be run on a live list and a plain one (see {@link LiveArrayList}). */
public final class ListRemovals {
    private ListRemovals() {}

    public static <E> Map<String, Consumer<List<E>>> ways(Predicate<? super E> doomed, E added) {
        Map<String, Consumer<List<E>>> w = new LinkedHashMap<>();
        w.put("iterator.remove", l -> {
            for (Iterator<E> it = l.iterator(); it.hasNext();) if (doomed.test(it.next())) it.remove();
        });
        w.put("removeIf", l -> l.removeIf(doomed));
        w.put("removeIf, the first match only", l -> {
            int[] n = {0};
            l.removeIf(e -> doomed.test(e) && n[0]++ == 0);
            l.removeIf(doomed);
        });
        w.put("removeAll", l -> l.removeAll(List.copyOf(l).stream().filter(doomed).toList()));
        w.put("retainAll", l -> l.retainAll(List.copyOf(l).stream().filter(e -> !doomed.test(e)).toList()));
        w.put("remove(Object)", l -> {
            for (E e : List.copyOf(l)) if (doomed.test(e)) l.remove(e);
        });
        w.put("index loop that steps back", l -> {
            for (int i = 0; i < l.size(); i++) if (doomed.test(l.get(i))) l.remove(i--);
        });
        w.put("index loop from the end", l -> {
            for (int i = l.size() - 1; i >= 0; i--) if (doomed.test(l.get(i))) l.remove(i);
        });
        w.put("listIterator, forwards", l -> {
            for (ListIterator<E> it = l.listIterator(); it.hasNext();) if (doomed.test(it.next())) it.remove();
        });
        w.put("listIterator, backwards", l -> {
            for (ListIterator<E> it = l.listIterator(l.size()); it.hasPrevious();) if (doomed.test(it.previous())) it.remove();
        });
        w.put("listIterator, with an addition at the end", l -> {
            ListIterator<E> it = l.listIterator();
            while (it.hasNext()) if (doomed.test(it.next())) it.remove();
            it.add(added);
            it.previous();
            it.remove();
        });
        w.put("subList", l -> {
            List<E> all = l.subList(0, l.size());
            all.removeIf(doomed);
            for (E e : all) if (doomed.test(e)) throw new AssertionError(e);
        });
        w.put("subList.clear", l -> {
            for (int i = 0; i < l.size(); i++) if (doomed.test(l.get(i))) l.subList(i, i-- + 1).clear();
        });
        return w;
    }
}
