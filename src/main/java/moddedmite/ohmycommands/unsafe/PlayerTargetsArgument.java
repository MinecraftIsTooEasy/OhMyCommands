package moddedmite.ohmycommands.unsafe;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.CommandBase;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Reads player targets for optional RIC suggestions; it does not execute commands or resolve players. */
public class PlayerTargetsArgument implements ArgumentType<String> {

    @Override
    public String parse(StringReader reader) {
        int start = reader.getCursor();
        while (reader.canRead() && reader.peek() != ' ') {
            reader.skip();
        }
        return reader.getString().substring(start, reader.getCursor());
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        MinecraftServer server = MinecraftServer.getServer();
        List<String> candidates = server == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(server.getAllUsernames()));
        candidates.addAll(List.of("@s", "@p", "@a", "@r"));
        for (String candidate : candidates) {
            if (CommandBase.doesStringStartWith(builder.getRemaining(), candidate)) {
                builder.suggest(candidate);
            }
        }
        return builder.buildFuture();
    }

    @Override
    public Collection<String> getExamples() {
        return List.of("Player", "@s", "@a");
    }
}
