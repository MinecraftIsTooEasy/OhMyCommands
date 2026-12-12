package moddedmite.ohmycommands.unsafe;

import mod.mitecreation.world.structure.MapGenCTRuins;
import moddedmite.ohmycommands.structure.NativeStructure;
import moddedmite.ohmycommands.structure.Structure;

import java.util.function.Consumer;

public class CreationAccess {

    public static void registerStructure(Consumer<Structure> registry) {
        registry.accept(new NativeStructure("Ruins", generator -> generator instanceof MapGenCTRuins, start -> true));
    }
}
