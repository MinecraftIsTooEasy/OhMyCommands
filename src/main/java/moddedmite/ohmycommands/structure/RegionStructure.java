package moddedmite.ohmycommands.structure;

import moddedmite.ohmycommands.api.ChunkPos;
import moddedmite.ohmycommands.api.RegionPos;
import moddedmite.ohmycommands.util.ChunkRand;
import net.minecraft.BiomeGenBase;
import net.minecraft.ChunkPosition;
import net.minecraft.World;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

public class RegionStructure extends Structure {
    public static final int LOCATE_RADIUS = 100;
    private final int spacing;
    private final int separation;
    private final int salt;
    private final List<BiomeGenBase> validBiomes;

    public RegionStructure(String key, int spacing, int separation, int salt, List<BiomeGenBase> validBiomes) {
        super(key);
        this.spacing = spacing;
        this.separation = separation;
        this.salt = salt;
        this.validBiomes = validBiomes;
    }

    public int getSalt() {
        return salt;
    }

    public int getSeparation() {
        return separation;
    }

    public int getSpacing() {
        return spacing;
    }

    public List<BiomeGenBase> getValidBiomes() {
        return validBiomes;
    }

    @Override
    public ChunkPosition locateAt(World world, int blockX, int blockY, int blockZ) {
        ChunkPos chunkHere = new ChunkPos(blockX >> 4, blockZ >> 4);
        RegionPos regionHere = chunkHere.toRegionPos(this.getSpacing());
        Random rand = new Random();
        ChunkPosition nearest = null;
        long nearestDistance = Long.MAX_VALUE;
        for (int radius = 0; radius <= LOCATE_RADIUS; radius++) {
            for (int rx = -radius; rx <= radius; rx++) {
                int zStep = rx == -radius || rx == radius ? 1 : radius * 2;
                for (int rz = -radius; rz <= radius; rz += zStep) {
                    int regionX = regionHere.getX() + rx;
                    int regionZ = regionHere.getZ() + rz;
                    ChunkPosition chunkPosition = this.getInRegion(rand, world, regionX, regionZ);
                    if (chunkPosition == null) continue;
                    long dx = (long) chunkPosition.x - blockX;
                    long dz = (long) chunkPosition.z - blockZ;
                    long distance = dx * dx + dz * dz;
                    if (distance < nearestDistance) {
                        nearestDistance = distance;
                        nearest = chunkPosition;
                    }
                }
            }
            // Only this implementation guarantees that candidates stay inside their placement region.
            if (getClass() == RegionStructure.class && nearest != null) {
                long width = (long) spacing * 16;
                long minOutside = Math.min(Math.min((long) blockX - ((long) regionHere.getX() - radius) * width,
                                ((long) regionHere.getX() + radius + 1) * width - blockX),
                        Math.min((long) blockZ - ((long) regionHere.getZ() - radius) * width,
                                ((long) regionHere.getZ() + radius + 1) * width - blockZ));
                if (nearestDistance < minOutside * minOutside) return nearest;
            }
        }
        return nearest;
    }

    @Override
    public int getRadiusFeedback() {
        return (LOCATE_RADIUS + 1) * this.spacing * 16;
    }

    @Nullable
    public ChunkPosition getInRegion(Random rand, World world, int regionX, int regionZ) {
        ChunkRand.setRegionSeed(rand, world.getSeed(), regionX, regionZ, this.getSalt());
        int chunkX = regionX * this.getSpacing() + rand.nextInt(this.getSpacing() - this.getSeparation());
        int chunkZ = regionZ * this.getSpacing() + rand.nextInt(this.getSpacing() - this.getSeparation());
        if (!world.getWorldChunkManager().areBiomesViable(chunkX * 16 + 8, chunkZ * 16 + 8, 0, this.getValidBiomes()))
            return null;
        return new ChunkPosition((chunkX << 4) + 8, 0, (chunkZ << 4) + 8);
    }
}
