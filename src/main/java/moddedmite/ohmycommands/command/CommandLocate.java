package moddedmite.ohmycommands.command;

import moddedmite.ohmycommands.api.BiomeAccessor;
import moddedmite.ohmycommands.structure.Structure;
import moddedmite.ohmycommands.structure.Structures;
import moddedmite.ohmycommands.util.LocateFeedback;
import moddedmite.ohmycommands.util.NameIDTranslator;
import net.minecraft.BiomeGenBase;
import net.minecraft.ChatMessageComponent;
import net.minecraft.ChunkCoordinates;
import net.minecraft.ChunkPosition;
import net.minecraft.CommandBase;
import net.minecraft.CommandException;
import net.minecraft.ICommandSender;
import net.minecraft.WrongUsageException;

import java.util.List;

import static moddedmite.ohmycommands.util.MiscUtil.completeLastWord;

public class CommandLocate extends CommandBase {

    @Override
    public String getCommandName() {
        return "locate";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.locate.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length != 2) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
        switch (args[0]) {
            case "structure" -> locateStructure(sender, args[1]);
            case "biome" -> locateBiome(sender, args[1]);
            default -> throw new WrongUsageException(getCommandUsage(sender));
        }
    }

    private static void locateStructure(ICommandSender sender, String name) {
        Structures.refresh(sender.getEntityWorld());
        Structure structure = Structures.getFromString(name);
        if (structure == null) throw new CommandException("commands.locate.structureNotExist", name);
        ChunkCoordinates here = sender.getPlayerCoordinates();
        ChunkPosition position = structure.locateAt(sender.getEntityWorld(), here.posX, here.posY, here.posZ);
        if (position == null) {
            if (!structure.checkCondition(sender)) return;
            sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                    "commands.locate.notFound", name, structure.getRadiusFeedback(sender.getEntityWorld())));
        } else {
            LocateFeedback.send(sender, "commands.locate.found", name, position);
        }
    }

    private static void locateBiome(ICommandSender sender, String name) {
        BiomeGenBase biome = NameIDTranslator.getBiomeByText(sender, name);
        if (biome == null) throw new CommandException("commands.locate.biome.invalid", name);
        int radius = 6400;
        ChunkCoordinates here = sender.getPlayerCoordinates();
        ChunkPosition position = ((BiomeAccessor) sender.getEntityWorld().getWorldChunkManager())
                .omc$locateBiome(biome, here.posX, here.posZ, radius);
        if (position != null) {
            LocateFeedback.send(sender, "commands.locate.biome.success", name, position);
        } else {
            sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                    "commands.locate.biome.not_found", name, radius));
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (!sender.canCommandSenderUseCommand(2, getCommandName())) return List.of();
        if (args.length == 1) {
            return completeLastWord(args, "structure", "biome");
        }
        if (args.length == 2 && args[0].equals("structure")) {
            return completeLastWord(args, Structures.getAvailableKeys(sender.getEntityWorld()).toArray(String[]::new));
        }
        if (args.length == 2 && args[0].equals("biome")) {
            return completeLastWord(args, NameIDTranslator.getBiomeTexts());
        }
        return List.of();
    }
}
