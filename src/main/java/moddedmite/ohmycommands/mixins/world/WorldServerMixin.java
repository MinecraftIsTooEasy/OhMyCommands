package moddedmite.ohmycommands.mixins.world;

import moddedmite.ohmycommands.api.OMCChunkProviderServer;
import net.minecraft.ChunkProviderServer;
import net.minecraft.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldServer.class)
public abstract class WorldServerMixin {

    @Shadow public ChunkProviderServer theChunkProviderServer;
    @Shadow public abstract void resetUpdateEntityTick();

    @Unique
    private boolean omc$hasForcedChunks() {
        OMCChunkProviderServer provider = theChunkProviderServer;
        return !provider.omc$GetChunks().isEmpty();
    }

    @Inject(method = {"shouldTimeProgress", "shouldRandomBlockTicksBePerformed"}, at = @At("RETURN"), cancellable = true)
    private void keepForcedWorldTicking(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && omc$hasForcedChunks()) cir.setReturnValue(true);
    }

    @Inject(method = "updateEntities", at = @At("HEAD"))
    private void keepForcedEntitiesTicking(CallbackInfo ci) {
        if (omc$hasForcedChunks()) resetUpdateEntityTick();
    }
}
