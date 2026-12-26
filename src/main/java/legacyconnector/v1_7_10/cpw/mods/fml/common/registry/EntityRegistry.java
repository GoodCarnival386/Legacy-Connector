package legacyconnector.v1_7_10.cpw.mods.fml.common.registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import org.kylebeep.legacyconnector.v1_7_10.entity.LegacyHosts;

/** Legacy entity registration: each registered class becomes a modern entity type run by a host. */
public class EntityRegistry {
    private static final EntityRegistry INSTANCE = new EntityRegistry();
    private static final List<Spawn> SPAWNS = Collections.synchronizedList(new ArrayList<>());
    private static int nextGlobalId = 300;

    /** A natural spawn entry ({@code addSpawn}). */
    public record Spawn(Class<?> entityClass, int weight, int min, int max, EnumCreatureType type, List<BiomeGenBase> biomes) {}

    public static EntityRegistry instance() {
        return INSTANCE;
    }

    /**
     * The mod registering: the one whose lifecycle runs now, else the mod the entity class comes from (a registration from a static initializer,
     * another thread or a late callback), so the type is named after that mod and not the layer.
     */
    private static org.kylebeep.legacyconnector.core.LegacyModRecord registering(Class<?> entityClass) {
        var c = org.kylebeep.legacyconnector.v1_7_10.LegacyModContainer1710.active();
        return c != null ? c.record() : LegacyHosts.ownerOf(entityClass);
    }

    private static String activeModId(Class<?> entityClass) {
        var r = registering(entityClass);
        return r == null ? "legacyconnector" : r.modernId;
    }

    private static String activeLegacyModId(Class<?> entityClass) {
        var r = registering(entityClass);
        return r == null ? null : r.legacyId;
    }

    public static void registerModEntity(Class<?> entityClass, String entityName, int id, Object mod, int trackingRange,
            int updateFrequency, boolean sendsVelocityUpdates) {
        String legacyMod = activeLegacyModId(entityClass);
        // FML names mod entities "<legacy mod id>.<name>" (their translation key is entity.<that>.name).
        String legacyName = legacyMod == null ? entityName : legacyMod + "." + entityName;
        LegacyHosts.register(entityClass, entityName, activeModId(entityClass), legacyName, trackingRange, updateFrequency, sendsVelocityUpdates);
        // FML recorded mod entities in EntityList's name tables (not its id tables), but refused a class the tables already named
        // (a vanilla class, or one registered before): renaming it left the vanilla name without its id, and code that maps
        // getStringFromID back through stringToIDMapping got null (spawner lists sorted by entity id).
        if (!legacyconnector.v1_7_10.net.minecraft.entity.EntityList.classToStringMapping.containsKey(entityClass)) {
            legacyconnector.v1_7_10.net.minecraft.entity.EntityList.stringToClassMapping.put(legacyName, entityClass);
            legacyconnector.v1_7_10.net.minecraft.entity.EntityList.classToStringMapping.put(entityClass, legacyName);
        }
        legacyconnector.v1_7_10.net.minecraft.entity.EntityList.mcc$registered(entityClass);
        REGISTRATIONS.put(entityClass, new EntityRegistration(entityClass, entityName, id, mod, trackingRange, updateFrequency, sendsVelocityUpdates));
    }

    private static final java.util.Map<Class<?>, EntityRegistration> REGISTRATIONS = new java.util.concurrent.ConcurrentHashMap<>();

    // FML's registration tables, as phantom fields of the singleton (mods read and edit them by reflection): live views of REGISTRATIONS
    @Deprecated private com.google.common.collect.BiMap<Class<?>, EntityRegistration> entityClassRegistrations;
    @Deprecated private com.google.common.collect.ListMultimap<legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer, EntityRegistration> entityRegistrations;
    @Deprecated private java.util.Map<String, legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer> entityNames;

    /** Names reserved through the entityNames table without a registration (FML used the table to refuse duplicate names). */
    private static final java.util.Map<String, legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer> MCC$RESERVED_NAMES = new java.util.concurrent.ConcurrentHashMap<>();

    public static com.google.common.collect.BiMap<Class<?>, EntityRegistration> mcc$get$entityClassRegistrations(EntityRegistry r) {
        return org.kylebeep.legacyconnector.core.LiveMaps.biMap(() -> com.google.common.collect.HashBiMap.create(REGISTRATIONS), (cls, reg) -> {
            if (cls != null && reg != null) REGISTRATIONS.put(cls, reg);
        }, REGISTRATIONS::remove);
    }

    public static com.google.common.collect.ListMultimap<legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer, EntityRegistration> mcc$get$entityRegistrations(EntityRegistry r) {
        return new com.google.common.collect.ForwardingListMultimap<>() {
            @Override
            protected com.google.common.collect.ListMultimap<legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer, EntityRegistration> delegate() {
                com.google.common.collect.ListMultimap<legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer, EntityRegistration> out = com.google.common.collect.ArrayListMultimap.create();
                for (EntityRegistration reg : REGISTRATIONS.values()) if (reg.getContainer() != null) out.put(reg.getContainer(), reg);
                return out;
            }

            @Override
            public boolean put(legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer mod, EntityRegistration reg) {
                if (reg == null || reg.getEntityClass() == null) return false;
                return REGISTRATIONS.put(reg.getEntityClass(), reg) != reg;
            }

            @Override
            public boolean remove(Object mod, Object reg) {
                return reg instanceof EntityRegistration er && er.getEntityClass() != null && REGISTRATIONS.remove(er.getEntityClass(), er);
            }
        };
    }

    public static java.util.Map<String, legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer> mcc$get$entityNames(EntityRegistry r) {
        return org.kylebeep.legacyconnector.core.LiveMaps.map(() -> {
            java.util.Map<String, legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer> out = new java.util.HashMap<>(MCC$RESERVED_NAMES);
            for (EntityRegistration reg : REGISTRATIONS.values()) if (reg.getEntityName() != null) out.put(reg.getEntityName(), reg.getContainer());
            return out;
        }, (name, mod) -> {
            if (name != null && mod != null) MCC$RESERVED_NAMES.put(name, mod);
        }, name -> {
            MCC$RESERVED_NAMES.remove(name);
            REGISTRATIONS.values().removeIf(reg -> name.equals(reg.getEntityName()));
        });
    }

    /** What a mod passed to {@link #registerModEntity}. */
    public static class EntityRegistration {
        private final Class<?> entityClass;
        private final String entityName;
        private final int modEntityId;
        private final Object mod;
        private final int trackingRange;
        private final int updateFrequency;
        private final boolean sendsVelocityUpdates;

        EntityRegistration(Class<?> entityClass, String entityName, int id, Object mod, int trackingRange, int updateFrequency, boolean velocity) {
            this.entityClass = entityClass;
            this.entityName = entityName;
            this.modEntityId = id;
            this.mod = mod;
            this.trackingRange = trackingRange;
            this.updateFrequency = updateFrequency;
            this.sendsVelocityUpdates = velocity;
        }

        public Class<?> getEntityClass() {
            return entityClass;
        }

        public String getEntityName() {
            return entityName;
        }

        public int getModEntityId() {
            return modEntityId;
        }

        /** The mod that registered the entity (1.7.10 kept its container; the registration remembers the mod object it was given). */
        public legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer getContainer() {
            return mod instanceof legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer c ? c
                    : legacyconnector.v1_7_10.cpw.mods.fml.common.FMLCommonHandler.instance().findContainerFor(mod);
        }

        public int getTrackingRange() {
            return trackingRange;
        }

        public int getUpdateFrequency() {
            return updateFrequency;
        }

        /** True when the entity is tracked by the vanilla rules (a mod without its own spawn packet): every layer entity is. */
        public boolean usesVanillaSpawning() {
            return true;
        }

        public boolean sendsVelocityUpdates() {
            return sendsVelocityUpdates;
        }
    }

    /** The registration of an entity class or of the nearest class above it that has one; 1.7.10's FML looked further up whatever the flag said. */
    public EntityRegistration lookupModSpawn(Class<?> entityClass, boolean keepLooking) {
        for (Class<?> c = entityClass; c != null && c != Object.class; c = c.getSuperclass()) {
            EntityRegistration own = REGISTRATIONS.get(c);
            if (own != null) return own;
        }
        return null;
    }

    /** The registration made for exactly this class. */
    public static EntityRegistration mcc$registered(Class<?> entityClass) {
        return REGISTRATIONS.get(entityClass);
    }

    /** The registration a mod made with the given mod entity id. */
    public EntityRegistration lookupModSpawn(legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer mod, int modEntityId) {
        for (EntityRegistration r : REGISTRATIONS.values()) {
            if (r.getModEntityId() == modEntityId && (mod == null || r.mod == null || r.mod == mod || r.mod.equals(mod.getMod()))) {
                return r;
            }
        }
        return null;
    }

    public static void registerGlobalEntityID(Class<?> entityClass, String entityName, int id) {
        boolean fresh = LegacyHosts.info(entityClass) == null;
        LegacyHosts.register(entityClass, entityName, activeModId(entityClass), 80, 3, true);
        if (fresh) LegacyHosts.markDefaultTracking(entityClass);
        legacyconnector.v1_7_10.net.minecraft.entity.EntityList.addMapping(entityClass, entityName, id);
    }

    public static void registerGlobalEntityID(Class<?> entityClass, String entityName, int id, int backgroundEggColour, int foregroundEggColour) {
        boolean fresh = LegacyHosts.info(entityClass) == null;
        LegacyHosts.register(entityClass, entityName, activeModId(entityClass), 80, 3, true);
        if (fresh) LegacyHosts.markDefaultTracking(entityClass);
        // The egg is created by EntityList when the egg info is recorded.
        legacyconnector.v1_7_10.net.minecraft.entity.EntityList.addMapping(entityClass, entityName, id, backgroundEggColour, foregroundEggColour);
    }

    public static synchronized int findGlobalUniqueEntityId() {
        return nextGlobalId++;
    }

    /** As in FML up to 1.7.10: the mob's first entry in each biome takes the new numbers, and another entry is added all the same. */
    public static void addSpawn(Class<?> entityClass, int weightedProb, int min, int max, EnumCreatureType typeOfCreature, BiomeGenBase... biomes) {
        if (entityClass == null || typeOfCreature == null || biomes == null) return;
        List<BiomeGenBase> list = new ArrayList<>();
        List<BiomeGenBase> changed = new ArrayList<>(); // the biome's own list held the first entry: no other one is changed
        for (BiomeGenBase b : biomes) {
            if (b == null) continue;
            var entries = b.getSpawnableList(typeOfCreature);
            if (entries == null) {
                list.add(b);
                continue;
            }
            int weight = mcc$ofGame(entityClass)
                    ? org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyEntitySpawns.gameMobWeight(registering(entityClass), weightedProb, typeOfCreature, b) : weightedProb;
            for (var e : entries) {
                if (e == null || e.entityClass != entityClass) continue;
                e.itemWeight = weight;
                e.minGroupCount = min;
                e.maxGroupCount = max;
                changed.add(b);
                break;
            }
            if (mcc$ofGame(entityClass)) entries.add(new BiomeGenBase.SpawnListEntry(entityClass, weight, min, max));
            else list.add(b);
        }
        synchronized (SPAWNS) {
            for (BiomeGenBase b : list) if (!changed.contains(b)) mcc$changeFirst(entityClass, weightedProb, min, max, typeOfCreature, b);
            if (!list.isEmpty()) SPAWNS.add(new Spawn(entityClass, weightedProb, min, max, typeOfCreature, list));
        }
    }

    /** A mob of the game: its entries stand in the biomes' own lists, where the game's others are. */
    private static boolean mcc$ofGame(Class<?> entityClass) {
        return entityClass.getName().startsWith("legacyconnector.v1_7_10.net.minecraft.entity.");
    }

    /** Gives the mob's first entry for the biome, if it has one, new numbers; the entry's other biomes keep theirs. */
    private static void mcc$changeFirst(Class<?> entityClass, int weight, int min, int max, EnumCreatureType type, BiomeGenBase biome) {
        for (int i = 0; i < SPAWNS.size(); i++) {
            Spawn s = SPAWNS.get(i);
            if (s.entityClass() != entityClass || s.type() != type || !s.biomes().contains(biome)) continue;
            List<BiomeGenBase> left = new ArrayList<>(s.biomes());
            left.remove(biome);
            SPAWNS.set(i, new Spawn(entityClass, weight, min, max, type, List.of(biome)));
            if (!left.isEmpty()) SPAWNS.add(i, new Spawn(entityClass, s.weight(), s.min(), s.max(), type, left));
            return;
        }
    }

    /** Takes the biomes out of the mob's earlier entries. */
    private static void mcc$forget(Class<?> entityClass, EnumCreatureType type, List<BiomeGenBase> biomes) {
        for (int i = SPAWNS.size() - 1; i >= 0; i--) {
            Spawn s = SPAWNS.get(i);
            if (s.entityClass() != entityClass || s.type() != type || java.util.Collections.disjoint(s.biomes(), biomes)) continue;
            List<BiomeGenBase> left = new ArrayList<>(s.biomes());
            left.removeAll(biomes);
            if (left.isEmpty()) SPAWNS.remove(i);
            else SPAWNS.set(i, new Spawn(entityClass, s.weight(), s.min(), s.max(), type, left));
        }
    }

    /** {@code addSpawn} by the entity's registered name. */
    public static void addSpawn(String entityName, int weightedProb, int min, int max, EnumCreatureType typeOfCreature, BiomeGenBase... biomes) {
        Class<?> cls = legacyconnector.v1_7_10.net.minecraft.entity.EntityList.stringToClassMapping.get(entityName);
        if (cls != null) addSpawn(cls, weightedProb, min, max, typeOfCreature, biomes);
    }

    public static void removeSpawn(String entityName, EnumCreatureType typeOfCreature, BiomeGenBase... biomes) {
        Class<?> cls = legacyconnector.v1_7_10.net.minecraft.entity.EntityList.stringToClassMapping.get(entityName);
        if (cls != null) removeSpawn(cls, typeOfCreature, biomes);
    }

    /** FML's hook that lets the tracker decide for a mod entity: the modern tracker handles every entity, so mods never get to take over. */
    public boolean tryTrackingEntity(legacyconnector.v1_7_10.net.minecraft.entity.EntityTracker tracker,
            legacyconnector.v1_7_10.net.minecraft.entity.Entity entity) {
        return false;
    }

    public static void removeSpawn(Class<?> entityClass, EnumCreatureType typeOfCreature, BiomeGenBase... biomes) {
        if (entityClass == null || typeOfCreature == null || biomes == null) return;
        List<BiomeGenBase> list = new ArrayList<>();
        for (BiomeGenBase b : biomes) {
            if (b == null) continue;
            list.add(b);
            var entries = b.getSpawnableList(typeOfCreature);
            if (entries != null) entries.removeIf(e -> e != null && e.entityClass == entityClass);
        }
        synchronized (SPAWNS) {
            mcc$forget(entityClass, typeOfCreature, list);
        }
    }

    public static List<Spawn> mcc$spawns() {
        synchronized (SPAWNS) {
            return List.copyOf(SPAWNS);
        }
    }
}
