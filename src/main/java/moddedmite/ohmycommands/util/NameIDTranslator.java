package moddedmite.ohmycommands.util;

import moddedmite.ohmycommands.reference.ModReference;
import moddedmite.ohmycommands.unsafe.RICAccess;
import net.minecraft.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import static net.minecraft.CommandBase.parseInt;
import static net.minecraft.CommandBase.parseIntBounded;

public class NameIDTranslator {

    private static final boolean RIC_BIOMES = ModReference.hasModVersion(ModReference.RIC, ">=1.5.7");
    // Native aliases belong to these instances, never to numeric slots reused by other mods.
    private static final Map<BiomeGenBase, String> BUILTIN_BIOME_KEYS = Map.ofEntries(
            Map.entry(BiomeGenBase.ocean, "minecraft:ocean"),
            Map.entry(BiomeGenBase.plains, "minecraft:plains"),
            Map.entry(BiomeGenBase.desert, "minecraft:desert"),
            Map.entry(BiomeGenBase.extremeHills, "minecraft:windswept_hills"),
            Map.entry(BiomeGenBase.forest, "minecraft:forest"),
            Map.entry(BiomeGenBase.taiga, "minecraft:taiga"),
            Map.entry(BiomeGenBase.swampland, "minecraft:swamp"),
            Map.entry(BiomeGenBase.river, "minecraft:river"),
            Map.entry(BiomeGenBase.hell, "minecraft:nether_wastes"),
            Map.entry(BiomeGenBase.sky, "minecraft:the_end"),
            Map.entry(BiomeGenBase.frozenOcean, "minecraft:frozen_ocean"),
            Map.entry(BiomeGenBase.frozenRiver, "minecraft:frozen_river"),
            Map.entry(BiomeGenBase.icePlains, "minecraft:snowy_plains"),
            Map.entry(BiomeGenBase.iceMountains, "minecraft:ice_mountains"),
            Map.entry(BiomeGenBase.beach, "minecraft:beach"),
            Map.entry(BiomeGenBase.desertHills, "minecraft:desert_hills"),
            Map.entry(BiomeGenBase.forestHills, "minecraft:forest_hills"),
            Map.entry(BiomeGenBase.taigaHills, "minecraft:taiga_hills"),
            Map.entry(BiomeGenBase.extremeHillsEdge, "minecraft:extreme_hills_edge"),
            Map.entry(BiomeGenBase.jungle, "minecraft:jungle"),
            Map.entry(BiomeGenBase.jungleHills, "minecraft:jungle_hills"),
            Map.entry(BiomeGenBase.underworld, "mite:underworld")
    );

    public static BiomeGenBase getBiomeByText(ICommandSender iCommandSender, String text) {
        for (BiomeGenBase biomeGenBase : BiomeGenBase.biomeList) {
            if (biomeGenBase == null) continue;
            if (biomeGenBase.biomeName.replace(" ", "").equalsIgnoreCase(text)
                    || text.equalsIgnoreCase(biomeKey(biomeGenBase))
                    || text.equalsIgnoreCase(BUILTIN_BIOME_KEYS.get(biomeGenBase))) {
                return biomeGenBase;
            }
        }
        if (!text.matches("[+-]?\\d+")) throw new CommandException("commands.locate.biome.invalid", text);
        int id = parseIntBounded(iCommandSender, text, 0, BiomeGenBase.biomeList.length - 1);
        return BiomeGenBase.biomeList[id];
    }

    public static String[] getBiomeTexts() {
        return Arrays.stream(BiomeGenBase.biomeList)
                .filter(Objects::nonNull)
                .flatMap(biome -> {
                    String key = biomeKey(biome);
                    String name = biome.biomeName.replace(" ", "");
                    return Stream.of(key, BUILTIN_BIOME_KEYS.get(biome), name).filter(Objects::nonNull);
                })
                .distinct()
                .sorted()
                .toArray(String[]::new);
    }

    private static String biomeKey(BiomeGenBase biome) {
        return RIC_BIOMES ? RICAccess.getBiomeKey(biome) : null;
    }

    public static Enchantment getEnchantmentByText(ICommandSender iCommandSender, String text) {
        for (Enchantment enchantment : Enchantment.enchantmentsList) {
            if (enchantment == null) continue;
            if (enchantment.getName().replace(" ", "").substring(12).equalsIgnoreCase(text)) {
                return enchantment;
            }
        }
        return Enchantment.enchantmentsList[parseInt(iCommandSender, text)];
    }

    public static String[] getEnchantmentTexts() {
        return Arrays.stream(Enchantment.enchantmentsList)
                .filter(Objects::nonNull)
                .map(x -> x.getName().replace(" ", ""))
                .map(x -> x.substring(12))
                .toArray(String[]::new);
    }

    public static String[] filterEnchantmentTexts(Item item) {
        return Arrays.stream(Enchantment.enchantmentsList)
                .filter(Objects::nonNull)
                .filter(enchantment -> enchantment.canEnchantItem(item))
                .map(x -> x.getName().replace(" ", ""))
                .map(x -> x.substring(12))
                .toArray(String[]::new);
    }

    public static int getBlockIDByText(ICommandSender iCommandSender, String text) {
        for (Block block : Block.blocksList) {
            if (block == null) continue;
            if (block.getUnlocalizedName().replace(" ", "").substring(5).equalsIgnoreCase(text)) {
                return block.blockID;
            }
        }
        return parseInt(iCommandSender, text);
    }

    public static String[] getBlockTexts() {
        return Arrays.stream(Block.blocksList)
                .filter(Objects::nonNull)
                .map(x -> x.getUnlocalizedName().replace(" ", ""))
                .map(x -> x.substring(5))
                .toArray(String[]::new);
    }

    public static Item getItemByText(ICommandSender iCommandSender, String text) {
        for (Item item : Item.itemsList) {
            if (item == null) continue;
            return item;
        }
        return Item.getItem(parseInt(iCommandSender, text));
    }

    public static String[] getStackTexts() {
        return Arrays.stream(Item.itemsList)
                .filter(Objects::nonNull)
                .map(x -> x.getUnlocalizedName().replace(" ", ""))
                .map(x -> x.substring(5))
                .toArray(String[]::new);
    }

    public static Potion getEffectIdByText(ICommandSender iCommandSender, String text) {
        for (Potion potionType : Potion.potionTypes) {
            if (potionType == null) continue;
            if (potionType.getName().replace(" ", "").substring(7).equalsIgnoreCase(text)) {
                return potionType;
            }
        }
        return Potion.potionTypes[parseInt(iCommandSender, text)];
    }

    public static String[] getEffectTexts() {
        return Arrays.stream(Potion.potionTypes)
                .filter(Objects::nonNull)
                .map(x -> x.getName().replace(" ", ""))
                .map(x -> x.substring(7))
                .toArray(String[]::new);
    }

    @SuppressWarnings("unchecked")
    public static String[] getEntityTexts() {
        List<EntityListEntry> entries = EntityList.entries;
        return entries.stream().map(x -> x.name).toArray(String[]::new);
    }

    public static Curse getCurseByText(ICommandSender iCommandSender, String text) {
        for (Curse curse : Curse.cursesList) {
            if (curse == null) continue;
            if (curse.key.equalsIgnoreCase(text)) {
                return curse;
            }
        }
        return Curse.cursesList[parseIntBounded(iCommandSender, text, 0, Curse.cursesList.length)];
    }

    public static String[] getCurseTexts() {
        return Arrays.stream(Curse.cursesList)
                .filter(Objects::nonNull)
                .map(x -> x.key)
                .toArray(String[]::new);
    }
}
