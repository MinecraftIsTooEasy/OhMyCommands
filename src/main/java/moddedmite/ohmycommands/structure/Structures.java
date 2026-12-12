package moddedmite.ohmycommands.structure;

import moddedmite.ohmycommands.reference.ModReference;
import moddedmite.ohmycommands.structure.structures.MineshaftStructure;
import moddedmite.ohmycommands.structure.structures.NetherFortressStructure;
import moddedmite.ohmycommands.structure.structures.StrongholdStructure;
import moddedmite.ohmycommands.structure.structures.VillageStructure;
import moddedmite.ohmycommands.unsafe.CreationAccess;
import net.minecraft.ComponentScatteredFeatureDesertPyramid;
import net.minecraft.ComponentScatteredFeatureJunglePyramid;
import net.minecraft.ComponentScatteredFeatureSwampHut;
import net.minecraft.MapGenScatteredFeature;
import net.minecraft.MapGenStructure;
import net.minecraft.World;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/** Live server-thread locator registry, including native IDs and legacy aliases. */
public class Structures {

    private static final Map<String, Structure> STRUCTURE_MAP = new HashMap<>();

    /** Native stronghold ring placement. */
    public static final Structure STRONGHOLD = register(new StrongholdStructure("minecraft:stronghold"));
    /** Native mineshaft starts. */
    public static final Structure MINESHAFT = register(new MineshaftStructure("minecraft:mineshaft"));
    /** Native villages and MITE prerequisites. */
    public static final Structure VILLAGE = register(new VillageStructure("minecraft:village"));
    /** Native desert temple starts. */
    public static final Structure DESERT_PYRAMID = register(new NativeStructure("minecraft:desert_pyramid",
            generator -> generator instanceof MapGenScatteredFeature,
            start -> start.getComponents().getFirst() instanceof ComponentScatteredFeatureDesertPyramid));
    /** Native jungle temple starts. */
    public static final Structure JUNGLE_TEMPLE = register(new NativeStructure("minecraft:jungle_pyramid",
            generator -> generator instanceof MapGenScatteredFeature,
            start -> start.getComponents().getFirst() instanceof ComponentScatteredFeatureJunglePyramid));
    /** Native swamp hut starts. */
    public static final Structure WITCH_HUT = register(new NativeStructure("minecraft:swamp_hut",
            generator -> generator instanceof MapGenScatteredFeature,
            start -> start.getComponents().getFirst() instanceof ComponentScatteredFeatureSwampHut));
    /** Native nether fortress starts. */
    public static final Structure NETHER_FORTRESS = register(new NetherFortressStructure("minecraft:fortress"));

    static {
        STRUCTURE_MAP.put("stronghold", STRONGHOLD);
        STRUCTURE_MAP.put("mineshaft", MINESHAFT);
        STRUCTURE_MAP.put("village", VILLAGE);
        STRUCTURE_MAP.put("desertPyramid", DESERT_PYRAMID);
        STRUCTURE_MAP.put("jungleTemple", JUNGLE_TEMPLE);
        STRUCTURE_MAP.put("witchHut", WITCH_HUT);
        STRUCTURE_MAP.put("netherFortress", NETHER_FORTRESS);
        if (ModReference.hasMod(ModReference.CREATION)) CreationAccess.registerStructure(Structures::register);
    }

    /** Registers a command name on the server thread before command execution.
     * @param <T> locator implementation type
     * @param instance locator whose key is registered, replacing an existing key
     * @return the registered instance
     */
    public static <T extends Structure> T register(T instance) {
        STRUCTURE_MAP.put(instance.getKey(), instance);
        return instance;
    }

    /** Discovers current native and mod generator names, including late registrations.
     * @param world initialized server dimension being queried
     */
    public static void refresh(World world) {
        for (MapGenStructure generator : NativeStructure.getGenerators(world)) {
            String name = generator.func_143025_a();
            String key = name.contains(".") ? name.replaceFirst("\\.", ":") : name;
            Structure existing = getFromString(key);
            if (existing != null) {
                STRUCTURE_MAP.putIfAbsent(name, existing);
                continue;
            }
            Structure locator = STRUCTURE_MAP.computeIfAbsent(key, ignored -> new NativeStructure(key,
                    candidate -> candidate.func_143025_a().equals(name), start -> true));
            STRUCTURE_MAP.putIfAbsent(name, locator);
        }
    }

    /** @param structure canonical ID or legacy alias, matched without case sensitivity
     * @return registered locator, or null for an unknown name
     */
    @Nullable
    public static Structure getFromString(String structure) {
        Structure result = STRUCTURE_MAP.get(structure);
        if (result != null) return result;
        return STRUCTURE_MAP.entrySet().stream().filter(entry -> entry.getKey().equalsIgnoreCase(structure))
                .map(Map.Entry::getValue).findFirst().orElse(null);
    }

    /** Discovers late registrations on the initialized world's server thread.
     * @param world server dimension whose active generators should be listed
     * @return sorted current-dimension names, including legacy aliases
     */
    public static List<String> getAvailableKeys(World world) {
        refresh(world);
        return STRUCTURE_MAP.entrySet().stream()
                .filter(entry -> !(entry.getValue() instanceof NativeStructure nativeStructure) || nativeStructure.isAvailable(world))
                .map(Map.Entry::getKey).sorted().toList();
    }

    /** @return sorted snapshot of all registered keys; use getAvailableKeys for dimension filtering */
    public static String[] generateTabCompletions() {
        return STRUCTURE_MAP.keySet().stream().sorted().toArray(String[]::new);
    }
}
