package moddedmite.ohmycommands.api;

import java.util.Set;

/** Persistent chunk tickets on a server's ChunkProviderServer. Use only on its server thread.
 * See docs/commands.md for coordinates, persistence and the loaded neighbor margin. */
public interface OMCChunkProviderServer {

    /** Adds a ticket, loads its neighborhood and marks the save dirty.
     * @param chunk ChunkCoordIntPair-packed valid chunk coordinates; caller owns count limits
     */
    void omc$AddChunk(long chunk);

    /** Removes a ticket and queues unused neighbors for normal unloading.
     * @param chunk ChunkCoordIntPair-packed chunk coordinates
     */
    void omc$RemoveChunk(long chunk);

    /** Removes all tickets in this dimension. */
    void omc$ClearChunks();

    /** @return unmodifiable live view of explicit packed tickets, excluding supporting neighbors */
    Set<Long> omc$GetChunks();

    /** Checks only explicit tickets in this dimension.
     * @param chunk ChunkCoordIntPair-packed chunk coordinates
     * @return whether the chunk has an explicit ticket
     */
    boolean omc$IsChunkForceLoaded(long chunk);
}
