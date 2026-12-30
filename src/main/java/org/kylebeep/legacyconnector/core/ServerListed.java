package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ObjIntConsumer;

/**
 * A client's list of the players the server lists ({@code playerInfoList}), kept as the old client kept it: the list is the client's own, the server only
 * adds the names that join, takes out the ones that leave and updates their ping. What a mod put in, took out or replaced stays so.
 */
public final class ServerListed<E> {
    private final Function<? super E, String> name;
    private final Function<String, ? extends E> make;
    private final ObjIntConsumer<? super E> ping;
    private ArrayList<E> list = new ArrayList<>();
    private Set<String> listed = new HashSet<>();

    public ServerListed(Function<? super E, String> name, Function<String, ? extends E> make, ObjIntConsumer<? super E> ping) {
        this.name = name;
        this.make = make;
        this.ping = ping;
    }

    /** The list after the server's names (with their pings) of this moment; a new list when somebody joined or left, so that a walk over the old one goes on. */
    public ArrayList<E> update(Map<String, Integer> now) {
        if (!listed.equals(now.keySet())) {
            var next = new ArrayList<>(list);
            var had = listed;
            next.removeIf(e -> had.contains(name.apply(e)) && !now.containsKey(name.apply(e)));
            Set<String> present = new HashSet<>();
            for (E e : next) present.add(name.apply(e));
            for (String joined : now.keySet()) if (!had.contains(joined) && !present.contains(joined)) next.add(make.apply(joined));
            list = next;
            listed = new HashSet<>(now.keySet());
        }
        for (E e : list) {
            Integer latency = now.get(name.apply(e));
            if (latency != null) ping.accept(e, latency);
        }
        return list;
    }
}
