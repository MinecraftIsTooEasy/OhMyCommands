package moddedmite.ohmycommands.command;

import net.minecraft.ChatMessageComponent;
import net.minecraft.CommandBase;
import net.minecraft.CommandException;
import net.minecraft.EntityPlayer;
import net.minecraft.ICommandSender;
import net.minecraft.NumberInvalidException;
import net.minecraft.PlayerNotFoundException;
import net.minecraft.PlayerSelector;
import net.minecraft.ServerPlayer;
import net.minecraft.WrongUsageException;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Implements the modern experience command grammar using MITE's active experience curve. */
public class CommandExperience extends CommandBase {

    @Override
    public String getCommandName() {
        return "xp";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.experience.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 3 && args[0].equals("query") && isUnit(args[2])) {
            queryExperience(sender, args[1], args[2].equals("levels"));
            return;
        }
        if (args.length < 3 || args.length > 4 || !isChangeOperation(args[0])
                || args.length == 4 && !isUnit(args[3])) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
        int amount = args[0].equals("set") ? parseIntWithMin(sender, args[2], 0) : parseInt(sender, args[2]);
        changeExperience(sender, args[1], amount, args[0].equals("add"), args.length == 4 && args[3].equals("levels"));
    }

    private static boolean isChangeOperation(String operation) {
        return operation.equals("add") || operation.equals("set");
    }

    private static boolean isUnit(String unit) {
        return unit.equals("points") || unit.equals("levels");
    }

    private static List<ServerPlayer> getTargets(ICommandSender sender, String target) {
        if (target.equals("@s")) {
            return List.of(getCommandSenderAsPlayer(sender));
        }
        if (target.startsWith("@")) {
            ServerPlayer[] players = PlayerSelector.matchPlayers(sender, target);
            if (players == null || players.length == 0) {
                throw new PlayerNotFoundException();
            }
            return List.of(players);
        }
        return List.of(getPlayer(sender, target));
    }

    private static void queryExperience(ICommandSender sender, String target, boolean levels) {
        List<ServerPlayer> targets = getTargets(sender, target);
        if (PlayerSelector.matchesMultiplePlayers(target) || targets.size() != 1) {
            throw new CommandException("argument.entity.toomany.players");
        }
        ServerPlayer player = targets.get(0);
        int value = levels ? player.getExperienceLevel() : getExperiencePoints(player);
        sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                "commands.experience.query." + (levels ? "levels" : "points"), player.getCommandSenderName(), value));
    }

    private static void changeExperience(ICommandSender sender, String target, int amount, boolean adding, boolean levels) {
        List<ServerPlayer> targets = getTargets(sender, target);
        Map<ServerPlayer, Integer> changes = new LinkedHashMap<>();
        for (ServerPlayer player : targets) {
            if (levels) {
                changes.put(player, getExperienceForLevel(player,
                        adding ? (long) player.getExperienceLevel() + amount : amount, adding));
            } else if (adding) {
                long experience = (long) player.experience + amount;
                if (experience >= Integer.MAX_VALUE) {
                    throw new NumberInvalidException("commands.experience.points.tooBig", Integer.MAX_VALUE - 1);
                }
                int minimumExperience = EntityPlayer.getExperienceRequired(player.getExperienceLevel(Integer.MIN_VALUE));
                changes.put(player, (int) Math.max(minimumExperience, experience));
            } else {
                int level = player.getExperienceLevel();
                int start = EntityPlayer.getExperienceRequired(level);
                long span = (long) EntityPlayer.getExperienceRequired(level + 1) - start;
                // Like modern set points, skip targets for which this would cross a level boundary.
                if (amount < span) {
                    changes.put(player, start + amount);
                }
            }
        }
        if (changes.isEmpty()) {
            throw new CommandException("commands.experience.set.points.invalid");
        }
        changes.forEach(CommandExperience::setTotalExperience);
        String key = "commands.experience." + (adding ? "add" : "set") + "." + (levels ? "levels" : "points") + ".success.";
        if (targets.size() == 1) {
            notifyAdmins(sender, key + "single", amount, targets.get(0).getCommandSenderName());
        } else {
            notifyAdmins(sender, key + "multiple", amount, changes.size());
        }
    }

    private static int getExperiencePoints(ServerPlayer player) {
        return (int) Math.max(0L, (long) player.experience - EntityPlayer.getExperienceRequired(player.getExperienceLevel()));
    }

    private static int getExperienceForLevel(ServerPlayer player, long targetLevel, boolean adding) {
        int currentLevel = player.getExperienceLevel();
        int minimumLevel = player.getExperienceLevel(Integer.MIN_VALUE);
        int maximumLevel = EntityPlayer.getHighestPossibleLevel();
        // Modern level addition clamps at the game's minimum; MITE allows negative levels.
        if (adding && targetLevel < minimumLevel) {
            return EntityPlayer.getExperienceRequired(minimumLevel);
        }
        if (targetLevel < minimumLevel || targetLevel > maximumLevel) {
            throw new NumberInvalidException("commands.experience.levels.outOfRange", targetLevel, minimumLevel, maximumLevel);
        }
        if (targetLevel == currentLevel) {
            return player.experience;
        }
        int currentStart = EntityPlayer.getExperienceRequired(currentLevel);
        long currentSpan = (long) EntityPlayer.getExperienceRequired(currentLevel + 1) - currentStart;
        int targetStart = EntityPlayer.getExperienceRequired((int) targetLevel);
        long targetSpan = (long) EntityPlayer.getExperienceRequired((int) targetLevel + 1) - targetStart;
        if (currentSpan <= 0 || targetSpan <= 0) {
            throw new NumberInvalidException("commands.experience.levels.invalidCurve");
        }
        long progress = Math.max(0L, (long) player.experience - currentStart);
        // MITE stores whole points; integer scaling avoids rounding into an unreachable next level.
        return targetStart + (int) (progress * targetSpan / currentSpan);
    }

    private static void setTotalExperience(ServerPlayer player, int experience) {
        long difference = (long) experience - player.experience;
        int adjustment = (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, difference));
        player.addExperience(adjustment);
        long remainder = difference - adjustment;
        if (remainder != 0) {
            player.addExperience((int) remainder);
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (!canCommandSenderUseCommand(sender)) {
            return List.of();
        }
        if (args.length == 1) {
            return completeLastWord(args, "add", "set", "query");
        }
        if (args.length == 2 && (isChangeOperation(args[0]) || args[0].equals("query"))) {
            List<String> candidates = new ArrayList<>(Arrays.asList(MinecraftServer.getServer().getAllUsernames()));
            candidates.addAll(List.of("@s", "@p", "@a", "@r"));
            return completeLastWord(args, candidates.toArray(String[]::new));
        }
        if (args.length == 3 && args[0].equals("query")) {
            return completeLastWord(args, "points", "levels");
        }
        if (args.length == 4 && isChangeOperation(args[0])) {
            try {
                int amount = Integer.parseInt(args[2]);
                if (args[0].equals("add") || amount >= 0) {
                    return completeLastWord(args, "points", "levels");
                }
            } catch (NumberFormatException ignored) {
                return List.of();
            }
        }
        return List.of();
    }

    private static List<String> completeLastWord(String[] args, String... candidates) {
        List<?> matches = getListOfStringsMatchingLastWord(args, candidates);
        return matches.stream().map(String.class::cast).toList();
    }
}
