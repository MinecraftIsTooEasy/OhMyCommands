package moddedmite.ohmycommands.unsafe;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import moddedmite.ohmycommands.structure.Structures;
import moddedmite.ohmycommands.util.NameIDTranslator;
import net.minecraft.ICommandSender;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/** Optional RIC argument for live structure/biome hints, including namespace colons. No game effects. */
public class LocateNameArgument implements ArgumentType<String> {

    private final boolean biome;

    /** @param biome true for biome names, false for registered structure names */
    public LocateNameArgument(boolean biome) {
        this.biome = biome;
    }

    @Override
    public String parse(StringReader reader) throws CommandSyntaxException {
        int start = reader.getCursor();
        while (reader.canRead() && !Character.isWhitespace(reader.peek())) reader.skip();
        if (reader.getCursor() == start) return StringArgumentType.word().parse(reader);
        return reader.getString().substring(start, reader.getCursor());
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        if (context.getSource() instanceof ICommandSender sender) {
            Collection<String> names = biome ? Arrays.asList(NameIDTranslator.getBiomeTexts())
                    : Structures.getAvailableKeys(sender.getEntityWorld());
            String prefix = builder.getRemainingLowerCase();
            for (String name : names) if (name.toLowerCase(Locale.ROOT).startsWith(prefix)) builder.suggest(name);
        }
        return builder.buildFuture();
    }

    @Override
    public Collection<String> getExamples() {
        return biome ? List.of("Plains", "Underworld") : List.of("minecraft:village", "miteitfrb:lich_castle");
    }
}
