package moddedmite.ohmycommands.mixins.world;

import moddedmite.ohmycommands.api.OMCChunkProviderServer;
import net.minecraft.ChunkCoordIntPair;
import net.minecraft.World;
import net.minecraft.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Mixin(World.class)
public abstract class WorldMixin {

    @Shadow protected Set<ChunkCoordIntPair> activeChunkSet;

    @Inject(method = "setActivePlayerChunks", at = @At("RETURN"))
    private void addForcedChunks(CallbackInfo ci) {
        if ((Object) this instanceof WorldServer world) {
            OMCChunkProviderServer provider = world.theChunkProviderServer;
            for (long chunk : provider.omc$GetChunks()) {
                activeChunkSet.add(new ChunkCoordIntPair((int) chunk, (int) (chunk >>> 32)));
            }
        }
    }
}
