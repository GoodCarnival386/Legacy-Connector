package org.kylebeep.legacyconnector.v1_16_5.newbiome.area;

import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import net.minecraft.world.level.ChunkPos;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits.PixelTransformer;

/** 1.16's {@code LazyArea}: a layer's pixels computed on demand, with a bounded cache shared by the stack (as 1.16, synchronized on it). */
public final class LazyArea implements Area {
    private final PixelTransformer transformer;
    private final Long2IntLinkedOpenHashMap cache;
    private final int maxCache;
    /** Where this area's (0, 0) lies: an area made for a 1.13 window is read from the window's corner, and shares the cache. */
    private final int dx, dz;

    public LazyArea(Long2IntLinkedOpenHashMap cache, int maxCache, PixelTransformer transformer) {
        this(cache, maxCache, transformer, 0, 0);
    }

    /** {@code transformer} is asked by the cells' own coordinates, {@code get} from (dx, dz). */
    private LazyArea(Long2IntLinkedOpenHashMap cache, int maxCache, PixelTransformer transformer, int dx, int dz) {
        this.cache = cache;
        this.maxCache = maxCache;
        this.transformer = transformer;
        this.dx = dx;
        this.dz = dz;
    }

    /** This area with its (0, 0) moved by (x, z). */
    public LazyArea moved(int x, int z) {
        return new LazyArea(this.cache, this.maxCache, this.transformer, this.dx + x, this.dz + z);
    }

    @Override
    public int get(int cellX, int cellZ) {
        int x = cellX + this.dx, z = cellZ + this.dz;
        long key = ChunkPos.asLong(x, z);
        synchronized (this.cache) {
            int cached = this.cache.get(key);
            if (cached != Integer.MIN_VALUE) return cached;
            int value = this.transformer.apply(x, z);
            this.cache.put(key, value);
            if (this.cache.size() > this.maxCache) {
                for (int i = 0; i < this.maxCache / 16; ++i) this.cache.removeFirstInt();
            }
            return value;
        }
    }

    public int getMaxCache() {
        return this.maxCache;
    }
}
