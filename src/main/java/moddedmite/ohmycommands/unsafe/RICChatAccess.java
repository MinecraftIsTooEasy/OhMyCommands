package moddedmite.ohmycommands.unsafe;

import moddedmite.rustedironcore.api.chat.ChatClickAction;
import moddedmite.rustedironcore.api.chat.ChatClickEvents;
import net.minecraft.ChatMessageComponent;

/** Optional RIC chat integration; load only with RIC 1.6.0 or later. */
public class RICChatAccess {

    /** Clicking the coordinate result suggests a teleport while preserving the player's Y. */
    public static void suggestTeleport(ChatMessageComponent message, int x, int z) {
        ChatClickEvents.set(message, ChatClickAction.SUGGEST_COMMAND, "/tp " + x + " ~ " + z);
    }
}
