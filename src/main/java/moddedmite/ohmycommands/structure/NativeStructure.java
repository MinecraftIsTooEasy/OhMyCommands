package moddedmite.ohmycommands.structure;

import moddedmite.ohmycommands.reference.ModReference;
import moddedmite.ohmycommands.unsafe.RICAccess;
import moddedmite.ohmycommands.util.ChunkRand;
import moddedmite.ohmycommands.util.ChunkStorage;
import net.minecraft.MapGenStructureData;
import net.minecraft.MapGenStructureIO;
import net.minecraft.NBTTagCompound;
import net.minecraft.ChunkPosition;
import net.minecraft.ChunkCoordIntPair;
import net.minecraft.ChunkProviderFlat;
import net.minecraft.ChunkProviderGenerate;
import net.minecraft.ChunkProviderHell;
import net.minecraft.ChunkProviderServer;
import net.minecraft.IChunkProvider;
import net.minecraft.MapGenNetherBridge;
import net.minecraft.MapGenScatteredFeature;
import net.minecraft.MapGenStronghold;
import net.minecraft.MapGenStructure;
import net.minecraft.MapGenVillage;
import net.minecraft.StructureStart;
import net.minecraft.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Random;
import java.util.function.Predicate;

/** Searches the world's actual generators on its server thread without generating chunks or
 * changing their random streams. Results identify structure start chunks (block coordinates). */
public class NativeStructure extends Structure {

    private static final int SEARCH_RADIUS = 100;
    private final Predicate<MapGenStructure> generatorFilter;
    private final Predicate<StructureStart> startFilter;

    /** Defines a locator using the world's registered generators and native structure starts.
     * @param key command name to register with Structures.register
     * @param generatorFilter selects actual generators in the current dimension
     * @param startFilter selects nonempty, sizeable starts, for example a temple subtype
     */
    public NativeStructure(String key, Predicate<MapGenStructure> generatorFilter, Predicate<StructureStart> startFilter) {
        super(key);
        this.generatorFilter = generatorFilter;
        this.startFilter = startFilter;
    }

    /** Lists generators installed in this world's chunk provider and optional RIC registry.
     * @param world initialized server world; call only on its server thread
     * @return new mutable list of generators; do not modify the generator state
     */
    public static List<MapGenStructure> getGenerators(World world) {
        List<MapGenStructure> generators = new ArrayList<>();
        IChunkProvider provider = ((ChunkProviderServer) world.getChunkProvider()).getChunkProvider();
        if (provider instanceof ChunkProviderGenerate normal) {
            if (!normal.mapFeaturesEnabled) return generators;
            generators.add(normal.strongholdGenerator);
            generators.add(normal.villageGenerator);
            generators.add(normal.mineshaftGenerator);
            generators.add(normal.scatteredFeatureGenerator);
        } else if (provider instanceof ChunkProviderHell hell) {
            generators.add(hell.genNetherBridge);
        } else if (provider instanceof ChunkProviderFlat flat) {
            for (Object generator : flat.structureGenerators) generators.add((MapGenStructure) generator);
        }
        // RIC's structure hooks run on terrain providers, not on the flat provider.
        if (!(provider instanceof ChunkProviderFlat) && ModReference.hasModVersion(ModReference.RIC, ">=1.4.1")) {
            for (MapGenStructure generator : RICAccess.getStructures(world)) {
                if (!generators.contains(generator)) generators.add(generator);
            }
        }
        return generators;
    }

    /** @param world initialized server world, used on its server thread
     * @return whether the current dimension actually runs a matching structure generator
     */
    public boolean isAvailable(World world) {
        return getGenerators(world).stream().anyMatch(generatorFilter);
    }

    @Override
    public int getRadiusFeedback() {
        return (SEARCH_RADIUS + 1) * 16;
    }

    @Override
    public int getRadiusFeedback(World world) {
        return getGenerators(world).stream().filter(generatorFilter)
                .mapToInt(generator -> spacing(generator) * (SEARCH_RADIUS + 1) * 16).max().orElse(getRadiusFeedback());
    }

    @Override
    @Nullable
    public ChunkPosition locateAt(World world, int blockX, int blockY, int blockZ) {
        ChunkPosition nearest = null;
        long nearestDistance = Long.MAX_VALUE;
        for (MapGenStructure generator : getGenerators(world)) {
            if (!generatorFilter.test(generator)) continue;
            ChunkPosition position = locateGenerator(generator, world, blockX, blockY, blockZ);
            if (position != null && distance(position, blockX, blockZ) < nearestDistance) {
                nearest = position;
                nearestDistance = distance(position, blockX, blockZ);
            }
        }
        return nearest;
    }

    @Nullable
    private ChunkPosition locateGenerator(MapGenStructure generator, World world, int blockX, int blockY, int blockZ) {
        World previousWorld = generator.worldObj;
        Random previousRandom = generator.rand;
        Random previousWorldRandom = world.rand;
        int previousIndex = generator.random_number_index;
        generator.worldObj = world;
        generator.rand = new Random();
        world.rand = new Random();
        try {

            int spacing = spacing(generator);
            int regionX = Math.floorDiv(blockX >> 4, spacing);
            int regionZ = Math.floorDiv(blockZ >> 4, spacing);
            ChunkPosition best = null;
            long bestDistance = Long.MAX_VALUE;
            Map<Long, StructureStart> savedStarts = new HashMap<>();
            Map<Long, NBTTagCompound> savedTags = new HashMap<>();
            if (previousWorld == world) {
                Map<?, ?> liveStarts = generator.structureMap;
                liveStarts.forEach((key, start) -> savedStarts.put((Long) key, (StructureStart) start));
            }
            MapGenStructureData savedData = (MapGenStructureData) world.loadItemData(MapGenStructureData.class, generator.func_143025_a());
            if (savedData != null) {
                for (Object value : savedData.func_143041_a().getTags()) {
                    if (!(value instanceof NBTTagCompound tag) || !tag.hasKey("ChunkX") || !tag.hasKey("ChunkZ")) continue;
                    int cx = tag.getInteger("ChunkX"), cz = tag.getInteger("ChunkZ");
                    if (Math.abs(Math.floorDiv(cx, spacing) - regionX) > SEARCH_RADIUS
                            || Math.abs(Math.floorDiv(cz, spacing) - regionZ) > SEARCH_RADIUS) continue;
                    long key = ChunkCoordIntPair.chunkXZ2Int(cx, cz);
                    savedTags.put(key, tag);
                    savedStarts.putIfAbsent(key, null);
                }
            }
            for (Map.Entry<Long, StructureStart> entry : savedStarts.entrySet()) {
                long key = entry.getKey();
                if (!(generator instanceof MapGenStronghold) && (Math.abs(Math.floorDiv((int) key, spacing) - regionX) > SEARCH_RADIUS
                        || Math.abs(Math.floorDiv((int) (key >>> 32), spacing) - regionZ) > SEARCH_RADIUS)) continue;
                ChunkPosition position = new ChunkPosition((int) key * 16 + 8, 0, (int) (key >>> 32) * 16 + 8);
                long distance = distance(position, blockX, blockZ);
                if (distance >= bestDistance) continue;
                // Read the saved position first; reconstruct components only when it can be nearer.
                StructureStart start = getSavedStart(world, key, savedStarts, savedTags);
                if (start != null && validStart(start)) {
                    best = position;
                    bestDistance = distance;
                }
            }
            if (generator instanceof MapGenStronghold) {
                ChunkRand.setCarverSeed(generator.rand, world.getSeed(), blockX >> 4, blockZ >> 4);
                generator.rand.nextInt();
                generator.canSpawnStructureAtCoords(blockX >> 4, blockZ >> 4);
                List<?> positions = generator.getCoordList();
                if (positions != null) for (Object value : positions) {
                    ChunkPosition position = (ChunkPosition) value;
                    if (distance(position, blockX, blockZ) < bestDistance) {
                        best = position;
                        bestDistance = distance(position, blockX, blockZ);
                    }
                }
                return best;
            }
            Random random = new Random();
            for (int radius = 0; radius <= SEARCH_RADIUS; radius++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    int zStep = dx == -radius || dx == radius ? 1 : radius * 2;
                    for (int dz = -radius; dz <= radius; dz += zStep) {
                        ChunkPosition candidate = candidate(generator, random, world, regionX + dx, regionZ + dz);
                        if (candidate == null || Math.abs((long) candidate.x) >= world.max_block_xz
                                || Math.abs((long) candidate.z) >= world.max_block_xz) continue;
                        long distance = distance(candidate, blockX, blockZ);
                        if (distance >= bestDistance) continue;
                        if (canGenerate(generator, world, candidate.x >> 4, candidate.z >> 4, savedStarts, savedTags)) {
                            best = candidate;
                            bestDistance = distance;
                        }
                    }
                }
                // Every unsearched cell is at least this far away in one horizontal axis.
                long minOutside = Math.min(Math.min((long) blockX - (long) (regionX - radius) * spacing * 16,
                                (long) (regionX + radius + 1) * spacing * 16 - blockX),
                        Math.min((long) blockZ - (long) (regionZ - radius) * spacing * 16,
                                (long) (regionZ + radius + 1) * spacing * 16 - blockZ));
                if (best != null && bestDistance < minOutside * minOutside) return best;
            }
            return best;
        } finally {
            generator.worldObj = previousWorld;
            generator.rand = previousRandom;
            generator.random_number_index = previousIndex;
            world.rand = previousWorldRandom;
        }
    }

    @Nullable
    private static StructureStart getSavedStart(World world, long key, Map<Long, StructureStart> starts, Map<Long, NBTTagCompound> tags) {
        NBTTagCompound tag = tags.remove(key);
        if (tag != null) {
            StructureStart start = MapGenStructureIO.func_143035_a(tag, world);
            if (start != null) starts.put(key, start);
        }
        return starts.get(key);
    }

    private boolean canGenerate(MapGenStructure generator, World world, int chunkX, int chunkZ, Map<Long, StructureStart> savedStarts, Map<Long, NBTTagCompound> savedTags) {
        StructureStart saved = getSavedStart(world, ChunkCoordIntPair.chunkXZ2Int(chunkX, chunkZ), savedStarts, savedTags);
        if (saved != null) return validStart(saved);
        if (!generator.isGenAllowedInChunk(world, chunkX, chunkZ)) return false;
        long seed = ChunkRand.setCarverSeed(generator.rand, world.getSeed(), chunkX, chunkZ);
        generator.random_number_index = (int) seed & 32767;
        generator.rand.nextInt(); // MapGenStructure.recursiveGenerate consumes this before the predicate.
        if (!generator.canSpawnStructureAtCoords(chunkX, chunkZ) || ChunkStorage.isTerrainPopulated(world, chunkX, chunkZ)) return false;
        return validStart(generator.getStructureStart(chunkX, chunkZ));
    }

    private boolean validStart(StructureStart start) {
        return start.isSizeableStructure() && !start.getComponents().isEmpty() && startFilter.test(start);
    }

    private static int spacing(MapGenStructure generator) {
        if (generator.getClass() == MapGenVillage.class) return ((MapGenVillage) generator).field_82665_g;
        if (generator.getClass() == MapGenScatteredFeature.class) return ((MapGenScatteredFeature) generator).maxDistanceBetweenScatteredFeatures;
        if (generator.getClass() == MapGenNetherBridge.class) return 16;
        return 1;
    }

    @Nullable
    private static ChunkPosition candidate(MapGenStructure generator, Random random, World world, int x, int z) {
        int spacing = spacing(generator);
        int chunkX = x * spacing;
        int chunkZ = z * spacing;
        if (generator.getClass() == MapGenVillage.class) {
            MapGenVillage village = (MapGenVillage) generator;
            ChunkRand.setRegionSeed(random, world.getSeed(), x, z, 10387312);
            chunkX += random.nextInt(spacing - village.field_82666_h);
            chunkZ += random.nextInt(spacing - village.field_82666_h);
        } else if (generator.getClass() == MapGenScatteredFeature.class) {
            MapGenScatteredFeature feature = (MapGenScatteredFeature) generator;
            ChunkRand.setRegionSeed(random, world.getSeed(), x, z, 14357617);
            chunkX += random.nextInt(spacing - feature.minDistanceBetweenScatteredFeatures);
            chunkZ += random.nextInt(spacing - feature.minDistanceBetweenScatteredFeatures);
        } else if (generator.getClass() == MapGenNetherBridge.class) {
            random.setSeed((long) (x ^ z << 4) ^ world.getSeed());
            random.nextInt();
            if (random.nextInt(3) != 0) return null;
            chunkX += 4 + random.nextInt(8);
            chunkZ += 4 + random.nextInt(8);
        }
        return new ChunkPosition(chunkX * 16 + 8, 0, chunkZ * 16 + 8);
    }

    private static long distance(ChunkPosition position, int x, int z) {
        long dx = (long) position.x - x;
        long dz = (long) position.z - z;
        return dx * dx + dz * dz;
    }
}
