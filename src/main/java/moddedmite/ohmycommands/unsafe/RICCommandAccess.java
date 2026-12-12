package moddedmite.ohmycommands.unsafe;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import moddedmite.rustedironcore.api.event.Handlers;
import net.minecraft.ICommandSender;

/** Optional enhanced command hints. Load only with RIC 1.6.0 or later, which provides Brigadier. */
public class RICCommandAccess {

    /** Registers native command syntax once during common initialization, after checking the RIC version. */
    public static void registerCommandSuggestions() {
        Handlers.Command.register(event -> {
            event.registerSuggestionTree(LiteralArgumentBuilder.<ICommandSender>literal("locate")
                    .requires(sender -> sender.canCommandSenderUseCommand(2, "locate"))
                    .then(LiteralArgumentBuilder.<ICommandSender>literal("structure").then(locateName(false)))
                    .then(LiteralArgumentBuilder.<ICommandSender>literal("biome").then(locateName(true))));
            event.registerSuggestionTree(
                LiteralArgumentBuilder.<ICommandSender>literal("xp")
                        .requires(sender -> sender.canCommandSenderUseCommand(2, "xp"))
                        .then(experienceChangeSuggestions("add", Integer.MIN_VALUE))
                        .then(experienceChangeSuggestions("set", 0))
                        .then(LiteralArgumentBuilder.<ICommandSender>literal("query")
                                .then(RequiredArgumentBuilder.<ICommandSender, String>argument("targets", new PlayerTargetsArgument())
                                        .then(LiteralArgumentBuilder.<ICommandSender>literal("points").executes(context -> 1))
                                        .then(LiteralArgumentBuilder.<ICommandSender>literal("levels").executes(context -> 1)))));
        });
    }

    private static RequiredArgumentBuilder<ICommandSender, String> locateName(boolean biome) {
        return RequiredArgumentBuilder.<ICommandSender, String>argument(biome ? "biome" : "structure", new LocateNameArgument(biome))
                .executes(context -> 1);
    }

    private static LiteralArgumentBuilder<ICommandSender> experienceChangeSuggestions(String operation, int minimumAmount) {
        // RIC uses terminal markers for usage hints. ICommand owns validation and all game effects.
        return LiteralArgumentBuilder.<ICommandSender>literal(operation)
                .then(RequiredArgumentBuilder.<ICommandSender, String>argument("targets", new PlayerTargetsArgument())
                        .then(RequiredArgumentBuilder.<ICommandSender, Integer>argument("amount", IntegerArgumentType.integer(minimumAmount))
                                .executes(context -> 1)
                                .then(LiteralArgumentBuilder.<ICommandSender>literal("points").executes(context -> 1))
                                .then(LiteralArgumentBuilder.<ICommandSender>literal("levels").executes(context -> 1))));
    }
}
