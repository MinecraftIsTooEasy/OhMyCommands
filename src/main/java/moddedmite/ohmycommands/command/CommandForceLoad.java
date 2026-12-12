package moddedmite.ohmycommands.command;

import moddedmite.ohmycommands.api.OMCChunkProviderServer;
import net.minecraft.ChatMessageComponent;
import net.minecraft.ChunkCoordIntPair;
import net.minecraft.ChunkCoordinates;
import net.minecraft.CommandBase;
import net.minecraft.CommandException;
import net.minecraft.ICommandSender;
import net.minecraft.WorldServer;
import net.minecraft.WrongUsageException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static moddedmite.ohmycommands.util.MiscUtil.completeLastWord;

public class CommandForceLoad extends CommandBase {

    private static final int MAX_CHUNKS = 256;
    private static final int MIN_CHUNK = -1875000;
    private static final int MAX_CHUNK = 1874999;

    @Override
    public String getCommandName() {
        return "forceLoad";
    }

    @Override
    public List<String> getCommandAliases() {
        return List.of("forceload");
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.forceLoad.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) throw new WrongUsageException(getCommandUsage(sender));
        WorldServer world = sender.getEntityWorld().getAsWorldServer();
        OMCChunkProviderServer provider = world.theChunkProviderServer;
        Set<Long> chunks = provider.omc$GetChunks();
        int dimension = world.getDimensionId();
        String action = args[0];
        if ((action.equals("clear") && args.length == 1)
                || (action.equals("remove") && args.length == 2 && args[1].equals("all"))) {
            int count = chunks.size();
            provider.omc$ClearChunks();
            notifyAdmins(sender, "commands.forceLoad.clear", count, dimension);
            return;
        }
        if (action.equals("get") || action.equals("query")) {
            if (args.length == 1) {
                String list = chunks.stream().sorted(Comparator.comparingInt((Long c) -> (int) (long) c)
                                .thenComparingInt(c -> (int) (c >>> 32)))
                        .map(c -> "[" + (int) (long) c + ", " + (int) (c >>> 32) + "]")
                        .collect(Collectors.joining(", "));
                sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                        "commands.forceLoad.list", dimension, chunks.size(), list));
            } else if (args.length == 3) {
                int x = parseIntBounded(sender, args[1], MIN_CHUNK, MAX_CHUNK);
                int z = parseIntBounded(sender, args[2], MIN_CHUNK, MAX_CHUNK);
                if (!provider.omc$IsChunkForceLoaded(ChunkCoordIntPair.chunkXZ2Int(x, z))) {
                    throw new CommandException("commands.forceLoad.notForced", x, z, dimension);
                }
                sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                        "commands.forceLoad.forced", x, z, dimension));
            } else {
                throw new WrongUsageException(getCommandUsage(sender));
            }
            return;
        }
        if ((!action.equals("add") && !action.equals("remove"))
                || (args.length != 1 && args.length != 3 && args.length != 5)) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
        ChunkCoordinates here = sender.getPlayerCoordinates();
        int x1 = args.length == 1 ? here.posX >> 4 : parseIntBounded(sender, args[1], MIN_CHUNK, MAX_CHUNK);
        int z1 = args.length == 1 ? here.posZ >> 4 : parseIntBounded(sender, args[2], MIN_CHUNK, MAX_CHUNK);
        int x2 = args.length == 5 ? parseIntBounded(sender, args[3], MIN_CHUNK, MAX_CHUNK) : x1;
        int z2 = args.length == 5 ? parseIntBounded(sender, args[4], MIN_CHUNK, MAX_CHUNK) : z1;
        long area = (Math.abs((long) x2 - x1) + 1) * (Math.abs((long) z2 - z1) + 1);
        if (area > MAX_CHUNKS) throw new CommandException("commands.forceLoad.tooMany", MAX_CHUNKS);
        boolean add = action.equals("add");
        List<Long> changed = new ArrayList<>();
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                long chunk = ChunkCoordIntPair.chunkXZ2Int(x, z);
                if (chunks.contains(chunk) != add) changed.add(chunk);
            }
        }
        if (changed.isEmpty()) throw new CommandException("commands.forceLoad." + action + ".unchanged");
        if (add && chunks.size() + changed.size() > MAX_CHUNKS) {
            throw new CommandException("commands.forceLoad.tooMany", MAX_CHUNKS);
        }
        for (long chunk : changed) {
            if (add) provider.omc$AddChunk(chunk);
            else provider.omc$RemoveChunk(chunk);
        }
        notifyAdmins(sender, "commands.forceLoad." + action + ".success", changed.size(), dimension);
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return completeLastWord(args, "add", "remove", "get", "clear", "query");
        }
        if (args[0].equals("remove") && args.length == 2 && "all".startsWith(args[1])) {
            return completeLastWord(args, "all", Integer.toString(sender.getPlayerCoordinates().posX >> 4));
        }
        boolean query = args[0].equals("get") || args[0].equals("query");
        if ((args[0].equals("add") || args[0].equals("remove") || query)
                && args.length >= 2 && args.length <= (query ? 3 : 5)) {
            ChunkCoordinates here = sender.getPlayerCoordinates();
            int coordinate = args.length % 2 == 0 ? here.posX >> 4 : here.posZ >> 4;
            return completeLastWord(args, Integer.toString(coordinate));
        }
        return null;
    }
}
