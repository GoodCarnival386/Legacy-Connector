package legacyconnector.v1_7_10.net.minecraft.client.resources;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.client.resources.data.IMetadataSerializer;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyResourcePacks;

/**
 * The packs of one resource domain, newest last: a lookup takes the newest pack that has the resource. Packs added here are
 * also served to the game (mods add their own sound or texture folders to a domain's manager).
 */
public class FallbackResourceManager implements IResourceManager {
    protected final List resourcePacks = new ArrayList();
    private final IMetadataSerializer frmMetadataSerializer;
    /** The packs at the bottom of the list the game itself loaded (the mods' jars): shown to mods, while the modern game serves their files. */
    private Set<Object> mcc$game = Set.of();

    public FallbackResourceManager(IMetadataSerializer serializer) {
        this.frmMetadataSerializer = serializer;
    }

    public void addResourcePack(IResourcePack pack) {
        resourcePacks.add(pack);
        LegacyResourcePacks.add(pack);
    }

    /** Shows the game's own packs of the domain, lowest first, below what mods added. */
    void mcc$gamePacks(List<IResourcePack> packs) {
        List<Object> all = new ArrayList<>(packs);
        for (Object o : resourcePacks) if (!mcc$game.contains(o) && !all.contains(o)) all.add(o);
        Set<Object> game = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        game.addAll(packs);
        mcc$game = game;
        if (all.equals(resourcePacks)) return;
        resourcePacks.clear();
        resourcePacks.addAll(all);
    }

    /** Whether a mod added a pack here. */
    boolean mcc$hasAdded() {
        for (Object o : resourcePacks) if (!mcc$game.contains(o)) return true;
        return false;
    }

    @Override
    public Set getResourceDomains() {
        return null;
    }

    @Override
    public IResource getResource(ResourceLocation location) throws IOException {
        for (int i = resourcePacks.size() - 1; i >= 0; i--) {
            IResourcePack pack = (IResourcePack) resourcePacks.get(i);
            if (pack.resourceExists(location)) return LegacyResourcePacks.resource(pack, location);
        }
        throw new FileNotFoundException(location.toString());
    }

    /** The newest pack a mod added that has {@code location}, or null. */
    public IResourcePack mcc$packWith(ResourceLocation location) {
        for (int i = resourcePacks.size() - 1; i >= 0; i--) {
            IResourcePack pack = (IResourcePack) resourcePacks.get(i);
            if (mcc$game.contains(pack)) continue; // the modern game has its files
            try {
                if (pack.resourceExists(location)) return pack;
            } catch (RuntimeException | LinkageError e) {
                // a broken pack serves nothing
            }
        }
        return null;
    }

    @Override
    public List getAllResources(ResourceLocation location) throws IOException {
        List out = new ArrayList();
        for (Object o : resourcePacks) {
            IResourcePack pack = (IResourcePack) o;
            if (pack.resourceExists(location)) out.add(LegacyResourcePacks.resource(pack, location));
        }
        if (out.isEmpty()) throw new FileNotFoundException(location.toString());
        return out;
    }

    static ResourceLocation getLocationMcmeta(ResourceLocation location) {
        return new ResourceLocation(location.getResourceDomain(), location.getResourcePath() + ".mcmeta");
    }
}
