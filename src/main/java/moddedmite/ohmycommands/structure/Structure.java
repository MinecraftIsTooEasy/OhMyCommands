package moddedmite.ohmycommands.structure;

import net.minecraft.ChunkPosition;
import net.minecraft.ICommandSender;
import net.minecraft.World;

import javax.annotation.Nullable;

/** Server-thread locator registered with {@link Structures}; coordinates and radii use blocks. */
public abstract class Structure {

    private final String key;

    /** @param key unique command argument used by /locate and Tab completion */
    public Structure(String key) {
        this.key = key;
    }

    /** @return the command argument identifying this locator */
    public String getKey() {
        return this.key;
    }

    /** Searches from a block position in an initialized server world.
     * @param world current dimension, used only on its server thread
     * @param blockX origin X in blocks
     * @param blockY origin Y in blocks
     * @param blockZ origin Z in blocks
     * @return a position in blocks, or null when no structure is found
     */
    @Nullable
    public abstract ChunkPosition locateAt(World world, int blockX, int blockY, int blockZ);

    /** @return the default search bound in blocks, used for failure feedback */
    public abstract int getRadiusFeedback();

    /** Returns the world's generator-specific search bound, defaulting to the existing radius.
     * @param world initialized server world being searched
     * @return search bound in blocks for failure feedback
     */
    public int getRadiusFeedback(World world) {
        return getRadiusFeedback();
    }

    /** Checks prerequisites and may send explanatory messages to the sender.
     * @param iCommandSender sender in the dimension being searched
     * @return true if the search may proceed
     */
    public boolean checkCondition(ICommandSender iCommandSender) {
        return true;
    }
}
