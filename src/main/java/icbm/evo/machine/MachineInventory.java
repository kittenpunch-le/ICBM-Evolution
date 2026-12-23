package icbm.evo.machine;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;
import java.util.function.Predicate;

/** Slots that each take one item of a certain kind. */
public class MachineInventory extends ItemStackHandler {
    private final List<Predicate<ItemStack>> filters;
    private final Runnable onChange;

    public MachineInventory(Runnable onChange, List<Predicate<ItemStack>> filters) {
        super(filters.size());
        this.onChange = onChange;
        this.filters = filters;
    }

    /** Empty one with the same slots, for the client side of a menu. */
    public MachineInventory createEmpty() {
        return new MachineInventory(() -> {
        }, filters);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return filters.get(slot).test(stack);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChange.run();
    }

    @Override
    public void setSize(int size) {
        // Loading must not change the number of slots
        super.setSize(filters == null ? size : filters.size());
    }
}
