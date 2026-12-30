package legacyconnector.v1_7_10.codechicken.nei.config;

import java.util.ArrayList;
import java.util.List;

/** Dumps a table indexed by id. Mode 0 lists the used ids, 1 the free ones, 2 both. */
public abstract class ArrayDumper<T> extends DataDumper {
    public ArrayDumper(String name) {
        super(name);
    }

    @Override
    public Iterable<String[]> dump(int mode) {
        List<String[]> lines = new ArrayList<>();
        T[] all = array();
        for (int id = 0; id < all.length; id++) {
            if (all[id] == null) {
                if (mode == 1 || mode == 2) lines.add(new String[] {Integer.toString(id), null, null, null, null});
            } else if (mode == 0 || mode == 2) {
                lines.add(dump(all[id], id));
            }
        }
        return lines;
    }

    public abstract T[] array();

    public abstract String[] dump(T obj, int id);
}
