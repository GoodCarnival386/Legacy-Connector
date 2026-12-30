package legacyconnector.v1_7_10.net.minecraft.network;

import java.util.concurrent.atomic.AtomicReference;

/**
 * 1.7.10's packet sizes by packet id, received and sent, which it reported with a Twitch broadcast. The layer's connections are the modern game's, with
 * other packets and ids, so {@link NetworkManager}'s own holds what mods count in it.
 */
public class NetworkStatistics {
    private static final org.apache.logging.log4j.Logger logger = org.apache.logging.log4j.LogManager.getLogger();
    private static final org.apache.logging.log4j.Marker NETSTAT_MARKER =
            org.apache.logging.log4j.MarkerManager.getMarker("NETSTAT_MARKER").addParents(NetworkManager.logMarkerStat);
    private final Tracker field_152480_c = new Tracker();
    private final Tracker field_152481_d = new Tracker();

    /** A packet came in: its id and size. */
    public void func_152469_a(int id, long size) {
        field_152480_c.func_152488_a(id, size);
    }

    /** A packet went out: its id and size. */
    public void func_152464_b(int id, long size) {
        field_152481_d.func_152488_a(id, size);
    }

    /** The bytes that came in. */
    public long func_152465_a() {
        return field_152480_c.func_152485_a();
    }

    /** The bytes that went out. */
    public long func_152471_b() {
        return field_152481_d.func_152485_a();
    }

    /** The packets that came in. */
    public long func_152472_c() {
        return field_152480_c.func_152489_b();
    }

    /** The packets that went out. */
    public long func_152473_d() {
        return field_152481_d.func_152489_b();
    }

    /** The packet with the most bytes that came in. */
    public PacketStat func_152477_e() {
        return field_152480_c.func_152484_c();
    }

    /** The packet that came in most often. */
    public PacketStat func_152467_f() {
        return field_152480_c.func_152486_d();
    }

    /** The packet with the most bytes that went out. */
    public PacketStat func_152475_g() {
        return field_152481_d.func_152484_c();
    }

    /** The packet that went out most often. */
    public PacketStat func_152470_h() {
        return field_152481_d.func_152486_d();
    }

    /** What came in of one packet. */
    public PacketStat func_152466_a(int id) {
        return field_152480_c.func_152487_a(id);
    }

    /** What went out of one packet. */
    public PacketStat func_152468_b(int id) {
        return field_152481_d.func_152487_a(id);
    }

    public static class PacketStat {
        private final int packetId;
        private final PacketStatData data;

        public PacketStat(int id, PacketStatData data) {
            packetId = id;
            this.data = data;
        }

        @Override
        public String toString() {
            return "PacketStat(" + packetId + ")" + data;
        }
    }

    static class PacketStatData {
        private final long totalBytes;
        private final int count;
        private final double averageBytes;

        private PacketStatData(long bytes, int count, double average) {
            totalBytes = bytes;
            this.count = count;
            averageBytes = average;
        }

        public PacketStatData func_152494_a(long size) {
            return new PacketStatData(size + totalBytes, count + 1, (double) ((size + totalBytes) / (count + 1)));
        }

        public long getTotalBytes() {
            return totalBytes;
        }

        public int getCount() {
            return count;
        }

        @Override
        public String toString() {
            return "{totalBytes=" + totalBytes + ", count=" + count + ", averageBytes=" + averageBytes + "}";
        }
    }

    static class Tracker {
        @SuppressWarnings("unchecked")
        private final AtomicReference<PacketStatData>[] field_152490_a = new AtomicReference[100];

        public Tracker() {
            for (int i = 0; i < 100; i++) field_152490_a[i] = new AtomicReference<>(new PacketStatData(0L, 0, 0.0D));
        }

        public void func_152488_a(int id, long size) {
            try {
                if (id < 0 || id >= 100) return;
                field_152490_a[id].updateAndGet(data -> data.func_152494_a(size));
            } catch (Exception e) {
                if (logger.isDebugEnabled()) logger.debug(NETSTAT_MARKER, "NetStat failed with packetId: " + id, e);
            }
        }

        public long func_152485_a() {
            long out = 0L;
            for (var at : field_152490_a) out += at.get().getTotalBytes();
            return out;
        }

        public long func_152489_b() {
            long out = 0L;
            for (var at : field_152490_a) out += at.get().getCount();
            return out;
        }

        public PacketStat func_152484_c() {
            return most(PacketStatData::getTotalBytes);
        }

        public PacketStat func_152486_d() {
            return most(PacketStatData::getCount);
        }

        private PacketStat most(java.util.function.ToLongFunction<PacketStatData> of) {
            int best = -1;
            PacketStatData data = new PacketStatData(-1L, -1, 0.0D);
            for (int i = 0; i < 100; i++) {
                PacketStatData here = field_152490_a[i].get();
                if (of.applyAsLong(here) > of.applyAsLong(data)) {
                    best = i;
                    data = here;
                }
            }
            return new PacketStat(best, data);
        }

        public PacketStat func_152487_a(int id) {
            return id < 0 || id >= 100 ? null : new PacketStat(id, field_152490_a[id].get());
        }
    }
}
