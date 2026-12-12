package moddedmite.ohmycommands.world;

import net.minecraft.ChunkCoordIntPair;
import net.minecraft.NBTTagCompound;
import net.minecraft.WorldSavedData;

import java.util.HashSet;
import java.util.Set;

/** Per-dimension chunk tickets stored by the server's native map storage. */
public class ForcedChunksSavedData extends WorldSavedData {

    private final Set<Long> chunks = new HashSet<>();

    /** Constructor used by MapStorage when loading a save.
     * @param name dimension-specific storage name, without a file extension
     */
    public ForcedChunksSavedData(String name) {
        super(name);
    }

    /** Server-thread ticket storage; callers must mark changes dirty.
     * @return mutable packed chunk tickets owned by this save data
     */
    public Set<Long> getChunks() {
        return chunks;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        chunks.clear();
        int[] coordinates = tag.getIntArray("Chunks");
        for (int i = 0; i + 1 < coordinates.length; i += 2) {
            chunks.add(ChunkCoordIntPair.chunkXZ2Int(coordinates[i], coordinates[i + 1]));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        int[] coordinates = new int[chunks.size() * 2];
        int i = 0;
        for (long chunk : chunks) {
            coordinates[i++] = (int) chunk;
            coordinates[i++] = (int) (chunk >>> 32);
        }
        tag.setIntArray("Chunks", coordinates);
    }
}
