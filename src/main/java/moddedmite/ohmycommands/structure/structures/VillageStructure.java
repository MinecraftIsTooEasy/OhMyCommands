package moddedmite.ohmycommands.structure.structures;

import moddedmite.ohmycommands.structure.NativeStructure;
import net.minecraft.BitHelper;
import net.minecraft.ChatMessageComponent;
import net.minecraft.DedicatedServer;
import net.minecraft.EnumChatFormatting;
import net.minecraft.ICommandSender;
import net.minecraft.MapGenVillage;
import net.minecraft.WorldInfo;
import net.minecraft.server.MinecraftServer;

/** Locates native villages and explains MITE's generation prerequisites. */
public class VillageStructure extends NativeStructure {

    /** Creates a server-side locator with the specified command key. */
    public VillageStructure(String key) {
        super(key, generator -> generator instanceof MapGenVillage, start -> true);
    }

    @Override
    public boolean checkCondition(ICommandSender iCommandSender) {
        if (DedicatedServer.isTournament()) {
            iCommandSender.sendChatToPlayer(ChatMessageComponent.createFromTranslationKey("commands.locate.village.tournament"));
            return false;
        }
        WorldInfo worldInfo = iCommandSender.getEntityWorld().getWorldInfo();
        if (worldInfo.getVillageConditions() < WorldInfo.getVillagePrerequisites()) {
            iCommandSender.sendChatToPlayer(ChatMessageComponent.createFromTranslationKey("commands.locate.village.requirement").setColor(EnumChatFormatting.YELLOW));
            if (!BitHelper.isBitSet(worldInfo.getVillageConditions(), 16)) {
                iCommandSender.sendChatToPlayer(ChatMessageComponent.createFromTranslationKey("commands.locate.village.ironPickaxe").setColor(EnumChatFormatting.YELLOW));
            }
            return false;
        } else if (MinecraftServer.getServer().worldServers[0].getDayOfWorld() < 60) {
            iCommandSender.sendChatToPlayer(ChatMessageComponent.createFromTranslationKey("commands.locate.village.day").setColor(EnumChatFormatting.YELLOW));
            return false;
        }
        return true;
    }

}
