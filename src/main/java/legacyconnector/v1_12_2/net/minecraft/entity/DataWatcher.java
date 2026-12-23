package legacyconnector.v1_12_2.net.minecraft.entity;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializer;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager;

/**
 * The 1.8.9 {@code DataWatcher} (ids 0 to 31 with a value of a few types) over the entity's {@link EntityDataManager}: each id a mod adds becomes a typed key
 * (id {@value #BASE} + its id, clear of the vanilla ones), so the values sync and persist as 1.12's do. Mods reach it through {@code entity.dataWatcher}, which the
 * loader turns into {@code Redirects189.dataWatcher(entity)} (forward/1.8.9/member-manual.tsv). Ids the mod never added read as the type's zero.
 */
public class DataWatcher {
    /** Key id of the mod's id 0. */
    public static final int BASE = 100;

    /** Weak: the watcher is the value of a map whose weak key is this entity ({@code Redirects189.WATCHERS}); held strongly, no entity was ever freed. */
    private final java.lang.ref.WeakReference<Entity> owner;
    private final Map<Integer, DataParameter<Object>> keys = new HashMap<>();
    private final Map<Integer, Class<?>> kinds = new HashMap<>();

    public DataWatcher(Entity owner) {
        this.owner = new java.lang.ref.WeakReference<>(owner);
    }

    /** The entity's values, or null when the game and the mod have let go of it. */
    private EntityDataManager data() {
        Entity entity = owner.get();
        return entity == null ? null : entity.getDataManager();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static DataSerializer serializerOf(Object value) {
        if (value instanceof Byte) return DataSerializers.BYTE;
        if (value instanceof Short || value instanceof Integer) return DataSerializers.VARINT;
        if (value instanceof Float) return DataSerializers.FLOAT;
        if (value instanceof String) return DataSerializers.STRING;
        if (value instanceof Boolean) return DataSerializers.BOOLEAN;
        if (value instanceof ItemStack) return DataSerializers.ITEM_STACK;
        return null;
    }

    private static Object stored(Object value) {
        return value instanceof Short s ? (Object) Integer.valueOf(s) : value;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public synchronized void addObject(int id, Object value) {
        DataSerializer serializer = serializerOf(value);
        if (serializer == null) throw new IllegalArgumentException("Unknown data type: " + (value == null ? "null" : value.getClass()));
        if (id < 0 || id > 31) throw new IllegalArgumentException("Data value id is too big with " + id + "! (Max is 31)");
        DataParameter<Object> key = new DataParameter<>(BASE + id, serializer);
        keys.put(id, key);
        kinds.put(id, value instanceof Short ? Short.class : value.getClass());
        EntityDataManager data = data();
        if (data != null) data.register(key, stored(value));
    }

    /** A value of a kind (0 byte, 1 short, 2 int, 3 float, 4 string, 5 stack, 6 position) that is not known yet. */
    public void addObjectByDataType(int id, int type) {
        addObject(id, switch (type) {
            case 0 -> (Object) (byte) 0;
            case 1 -> (short) 0;
            case 2 -> 0;
            case 3 -> 0.0F;
            case 4 -> "";
            case 5 -> ItemStack.EMPTY;
            case 6 -> legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.ORIGIN;
            default -> throw new IllegalArgumentException("Unknown data type: " + type);
        });
    }

    public synchronized void updateObject(int id, Object value) {
        DataParameter<Object> key = keys.get(id);
        if (key == null) return;
        if (value == null && ItemStack.class == kinds.get(id)) value = ItemStack.EMPTY;
        EntityDataManager data = data();
        if (data != null) data.set(key, stored(value));
    }

    private synchronized Object value(int id) {
        DataParameter<Object> key = keys.get(id);
        EntityDataManager data = key == null ? null : data();
        return data == null ? null : data.get(key);
    }

    public byte getWatchableObjectByte(int id) {
        return value(id) instanceof Number n ? n.byteValue() : 0;
    }

    public short getWatchableObjectShort(int id) {
        return value(id) instanceof Number n ? n.shortValue() : 0;
    }

    public int getWatchableObjectInt(int id) {
        return value(id) instanceof Number n ? n.intValue() : 0;
    }

    public float getWatchableObjectFloat(int id) {
        return value(id) instanceof Number n ? n.floatValue() : 0f;
    }

    public String getWatchableObjectString(int id) {
        return value(id) instanceof String s ? s : "";
    }

    public ItemStack getWatchableObjectItemStack(int id) {
        return value(id) instanceof ItemStack s ? s : ItemStack.EMPTY;
    }

    /** Whether the id was added (1.8 {@code DataWatcher.isBlank} only told for none at all). */
    public synchronized boolean getIsBlank() {
        return keys.isEmpty();
    }
}
