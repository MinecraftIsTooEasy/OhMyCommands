package moddedmite.ohmycommands.unsafe;

import moddedmite.ohmycommands.mixins.compat.MapGenHandlerMixin;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.world.Dimension;
import moddedmite.rustedironcore.registry.Registries;
import net.minecraft.BiomeGenBase;
import net.minecraft.MapGenStructure;
import net.minecraft.ResourceLocation;
import net.minecraft.World;

import javax.annotation.Nullable;
import java.util.List;

/** Optional RIC registry access on the game lifecycle thread, after registration.
 * Callers check each method's required version before loading this class.
 */
public class RICAccess {

    /** Reads the current dimension's generators without changing the registry (RIC >=1.4.1).
     * @param world initialized server world, queried on its server thread
     * @return registered generators for this dimension; do not modify the returned list
     */
    public static List<MapGenStructure> getStructures(World world) {
        return ((MapGenHandlerMixin) Handlers.MapGen).omc$getStructureMap()
                .getOrDefault(Dimension.fromWorld(world), List.of());
    }

    /** Reads RIC's live biome registry (>=1.5.7), returning null for an unnamed native instance.
     * @param biome existing native biome; this lookup does not register or change it
     * @return namespaced resource identifier, or null when no identifier has been registered
     */
    @Nullable
    public static String getBiomeKey(BiomeGenBase biome) {
        ResourceLocation key = Registries.MOD_BIOME.getKey(biome);
        return key == null ? null : key.toString();
    }
}
