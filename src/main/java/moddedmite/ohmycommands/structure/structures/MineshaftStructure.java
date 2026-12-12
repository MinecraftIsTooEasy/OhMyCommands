package moddedmite.ohmycommands.structure.structures;

import moddedmite.ohmycommands.structure.NativeStructure;
import net.minecraft.MapGenMineshaft;

/** Locates the world's native mineshaft generator. */
public class MineshaftStructure extends NativeStructure {

    /** Creates a server-side locator with the specified command key. */
    public MineshaftStructure(String key) {
        super(key, generator -> generator instanceof MapGenMineshaft, start -> true);
    }
}
