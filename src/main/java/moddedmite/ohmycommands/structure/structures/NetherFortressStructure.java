package moddedmite.ohmycommands.structure.structures;

import moddedmite.ohmycommands.structure.NativeStructure;
import net.minecraft.MapGenNetherBridge;

/** Locates the world's native netherfortress generator. */
public class NetherFortressStructure extends NativeStructure {

    /** Creates a server-side locator with the specified command key. */
    public NetherFortressStructure(String key) {
        super(key, generator -> generator instanceof MapGenNetherBridge, start -> true);
    }
}
