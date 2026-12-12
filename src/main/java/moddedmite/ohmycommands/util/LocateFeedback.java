package moddedmite.ohmycommands.util;

import moddedmite.ohmycommands.reference.ModReference;
import moddedmite.ohmycommands.unsafe.RICChatAccess;
import net.minecraft.ChatMessageComponent;
import net.minecraft.ChunkPosition;
import net.minecraft.EnumChatFormatting;
import net.minecraft.ICommandSender;

/** Localized coordinate feedback, optionally clickable when RIC provides chat events. */
public class LocateFeedback {

    /** Sends the result to the command sender. Never touches a server or client clipboard. */
    public static void send(ICommandSender sender, String key, String name, ChunkPosition position) {
        ChatMessageComponent coordinates = ChatMessageComponent.createFromText("[" + position.x + ", ~, " + position.z + "]")
                .setColor(EnumChatFormatting.GREEN).setUnderline(true);
        long dx = (long) position.x - sender.getPlayerCoordinates().posX;
        long dz = (long) position.z - sender.getPlayerCoordinates().posZ;
        int distance = (int) Math.sqrt(dx * dx + dz * dz);
        if (ModReference.hasModVersion(ModReference.RIC, ">=1.6.0")) {
            RICChatAccess.suggestTeleport(coordinates, position.x, position.z);
        }
        sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(key, name, coordinates, distance));
    }
}
