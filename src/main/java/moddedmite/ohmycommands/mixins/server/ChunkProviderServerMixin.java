package moddedmite.ohmycommands.mixins.server;

import moddedmite.ohmycommands.api.OMCChunkProviderServer;
import moddedmite.ohmycommands.world.ForcedChunksSavedData;
import net.minecraft.Chunk;
import net.minecraft.ChunkCoordIntPair;
import net.minecraft.ChunkProviderServer;
import net.minecraft.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Mixin(ChunkProviderServer.class)
public abstract class ChunkProviderServerMixin implements OMCChunkProviderServer {

    @Shadow public WorldServer worldObj;
    @Shadow private Set<Long> chunksToUnload;
    @Shadow public abstract Chunk loadChunk(int x, int z);
    @Shadow public abstract void unloadChunksIfNotNearSpawn(int x, int z);
    @Unique private ForcedChunksSavedData omc$forcedChunks;
    @Unique private final Set<Long> omc$retainedChunks = new HashSet<>();
    @Unique private boolean omc$restored;

    @Unique
    private ForcedChunksSavedData omc$getSavedData() {
        if (omc$forcedChunks == null) {
            String name = "ohmycommands_forceload_" + worldObj.getDimensionId();
            omc$forcedChunks = (ForcedChunksSavedData) worldObj.loadItemData(ForcedChunksSavedData.class, name);
            if (omc$forcedChunks == null) {
                omc$forcedChunks = new ForcedChunksSavedData(name);
                worldObj.setItemData(name, omc$forcedChunks);
            }
        }
        return omc$forcedChunks;
    }

    @Unique
    private void omc$updateRetainedChunks() {
        Set<Long> previous = new HashSet<>(omc$retainedChunks);
        omc$retainedChunks.clear();
        for (long chunk : omc$getSavedData().getChunks()) {
            int x = (int) chunk;
            int z = (int) (chunk >>> 32);
            // Native entity updates require a 32-block loaded margin.
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    omc$retainedChunks.add(ChunkCoordIntPair.chunkXZ2Int(x + dx, z + dz));
                }
            }
        }
        for (long chunk : omc$retainedChunks) {
            chunksToUnload.remove(chunk);
            if (!previous.contains(chunk)) loadChunk((int) chunk, (int) (chunk >>> 32));
        }
        previous.removeAll(omc$retainedChunks);
        for (long chunk : previous) {
            int x = (int) chunk;
            int z = (int) (chunk >>> 32);
            if (worldObj.getPlayerManager().getOrCreateChunkWatcher(x, z, false) == null) {
                unloadChunksIfNotNearSpawn(x, z);
            }
        }
    }

    @Inject(method = "unloadChunksIfNotNearSpawn", at = @At("HEAD"), cancellable = true)
    private void keepForcedChunks(int x, int z, CallbackInfo ci) {
        if (omc$retainedChunks.contains(ChunkCoordIntPair.chunkXZ2Int(x, z))) ci.cancel();
    }

    @Inject(method = "unloadQueuedChunks", at = @At("HEAD"))
    private void restoreForcedChunks(CallbackInfoReturnable<Boolean> cir) {
        if (!omc$restored) {
            omc$restored = true;
            omc$updateRetainedChunks();
        }
        chunksToUnload.removeAll(omc$retainedChunks);
    }

    @Override
    public void omc$AddChunk(long chunk) {
        if (omc$getSavedData().getChunks().add(chunk)) {
            omc$forcedChunks.markDirty();
            omc$updateRetainedChunks();
        }
    }

    @Override
    public void omc$RemoveChunk(long chunk) {
        if (omc$getSavedData().getChunks().remove(chunk)) {
            omc$forcedChunks.markDirty();
            omc$updateRetainedChunks();
        }
    }

    @Override
    public void omc$ClearChunks() {
        if (!omc$getSavedData().getChunks().isEmpty()) {
            omc$forcedChunks.getChunks().clear();
            omc$forcedChunks.markDirty();
            omc$updateRetainedChunks();
        }
    }

    @Override
    public Set<Long> omc$GetChunks() {
        return Collections.unmodifiableSet(omc$getSavedData().getChunks());
    }

    @Override
    public boolean omc$IsChunkForceLoaded(long chunk) {
        return omc$getSavedData().getChunks().contains(chunk);
    }
}
