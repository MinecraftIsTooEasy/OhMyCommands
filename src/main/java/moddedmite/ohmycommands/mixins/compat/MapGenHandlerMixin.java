package moddedmite.ohmycommands.mixins.compat;

import net.minecraft.MapGenStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.Map;

/** Optional access to RIC's actual per-dimension structure registrations. */
@Pseudo
@Mixin(targets = "moddedmite.rustedironcore.api.event.handler.MapGenHandler", remap = false)
public interface MapGenHandlerMixin {

    /** Returns the registry for server-thread lookup; callers must not modify it. */
    @Accessor(value = "STRUCTURE_MAP", remap = false)
    Map<?, List<MapGenStructure>> omc$getStructureMap();
}
