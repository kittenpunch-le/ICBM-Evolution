package icbm.evo.blast;

import net.minecraft.core.BlockPos;

import java.util.function.Consumer;

/** Edits a list of blocks a few at a time. */
public class BlockQueue {
    private final long[] blocks;
    private final Consumer<BlockPos> edit;
    private int index;

    public BlockQueue(long[] blocks, Consumer<BlockPos> edit) {
        this.blocks = blocks;
        this.edit = edit;
    }

    public boolean step() {
        for (int i = 0; i < 16 && index < blocks.length; i++) {
            edit.accept(BlockPos.of(blocks[index++]));
        }
        return index >= blocks.length;
    }
}
