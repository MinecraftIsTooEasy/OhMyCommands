package moddedmite.ohmycommands.reference;

import net.xiaoyu233.fml.FishModLoader;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;

public class ModReference {

    public static final String CREATION = "creation";
    public static final String RIC = "rusted_iron_core";

    public static boolean hasMod(String modId) {
        return FishModLoader.hasMod(modId);
    }

    /** Checks an optional mod's version before loading its integration classes. */
    public static boolean hasModVersion(String modId, String requirement) {
        try {
            VersionPredicate predicate = VersionPredicate.parse(requirement);
            return FishModLoader.getModContainer(modId)
                    .map(mod -> predicate.test(mod.getMetadata().getVersion())).orElse(false);
        } catch (VersionParsingException e) {
            throw new IllegalArgumentException("Invalid mod version requirement: " + requirement, e);
        }
    }

}
