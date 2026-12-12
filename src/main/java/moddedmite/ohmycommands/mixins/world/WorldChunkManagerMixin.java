package moddedmite.ohmycommands.mixins.world;

import moddedmite.ohmycommands.api.BiomeAccessor;
import net.minecraft.BiomeGenBase;
import net.minecraft.ChunkPosition;
import net.minecraft.WorldChunkManager;
import net.minecraft.WorldChunkManagerHell;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(WorldChunkManager.class)
public class WorldChunkManagerMixin implements BiomeAccessor {

    @Override
    public ChunkPosition omc$locateBiome(BiomeGenBase biome, int x, int z, int radius) {
        WorldChunkManager manager = (WorldChunkManager) (Object) this;
        if (manager.getBiomeGenAt(x, z) == biome) return new ChunkPosition(x, 0, z);
        if (manager.getClass() == WorldChunkManagerHell.class) return null;
        // Modern horizontal sampling, adapted to MITE's two-dimensional biome map.
        int step = 32;
        ChunkPosition nearest = null;
        long best = Long.MAX_VALUE;
        for (int ring = 1; ring <= radius / step; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                int zStep = dx == -ring || dx == ring ? 1 : ring * 2;
                for (int dz = -ring; dz <= ring; dz += zStep) {
                    long distance = (long) dx * dx + (long) dz * dz;
                    if (distance >= best) continue;
                    int sampleX = x + dx * step;
                    int sampleZ = z + dz * step;
                    if (manager.getBiomeGenAt(sampleX, sampleZ) == biome) {
                        nearest = new ChunkPosition(sampleX, 0, sampleZ);
                        best = distance;
                    }
                }
            }
            if (nearest != null && best < (long) (ring + 1) * (ring + 1)) return nearest;
        }
        return nearest;
    }
}
