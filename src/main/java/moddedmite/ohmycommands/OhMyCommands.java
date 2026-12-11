package moddedmite.ohmycommands;

import moddedmite.ohmycommands.reference.ModReference;
import moddedmite.ohmycommands.unsafe.RICCommandAccess;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import net.xiaoyu233.fml.FishModLoader;
import net.xiaoyu233.fml.ModResourceManager;

public class OhMyCommands implements ModInitializer {

    public static final String MOD_ID = "ohmycommands";

    public static final boolean debugMode = false;

    @Override
    public void onInitialize() {
        ModResourceManager.addResourcePackDomain(MOD_ID);
        try {
            VersionPredicate ricVersion = VersionPredicate.parse(">=1.6.0");
            FishModLoader.getModContainer(ModReference.RIC)
                    .filter(ric -> ricVersion.test(ric.getMetadata().getVersion()))
                    .ifPresent(ric -> RICCommandAccess.registerCommandSuggestions());
        } catch (VersionParsingException e) {
            throw new IllegalStateException("Invalid RIC version requirement", e);
        }
    }
}
