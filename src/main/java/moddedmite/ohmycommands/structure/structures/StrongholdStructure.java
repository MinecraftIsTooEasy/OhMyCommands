package moddedmite.ohmycommands.structure.structures;

import moddedmite.ohmycommands.structure.NativeStructure;
import net.minecraft.MapGenStronghold;
import net.minecraft.World;

/** Locates the world's native stronghold generator. */
public class StrongholdStructure extends NativeStructure {

    /** Creates a server-side locator with the specified command key. */
    public StrongholdStructure(String key) {
        super(key, generator -> generator instanceof MapGenStronghold, start -> true);
    }

    @Override
    public int getRadiusFeedback(World world) {
        return world.max_block_xz;
    }
}
