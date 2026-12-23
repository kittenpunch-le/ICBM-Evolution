package icbm.evo.machine;

import icbm.evo.reg.ICBMMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Slots of any machine, followed by the player inventory. */
public class MachineMenu extends AbstractContainerMenu {
    private static final int BATTERY_X = 141, MISSILE_X = 88, SLOT_Y = 47, INVENTORY_X = 7;

    /** Machines have a battery slot, launchers also one for the missile in front of it. */
    public record Layout(boolean missileSlot, int inventoryY) {
    }

    private final MachineBlockEntity machine;
    private final int machineSlots;

    public MachineMenu(int id, Inventory inventory, MachineBlockEntity machine, IItemHandlerModifiable items) {
        super(ICBMMenus.MACHINE.get(), id);
        this.machine = machine;
        Layout layout = machine.getLayout();
        if (layout.missileSlot()) {
            addSlot(new SlotItemHandler(items, 0, MISSILE_X, SLOT_Y));
        }
        addSlot(new SlotItemHandler(items, machine.getBatterySlot(), BATTERY_X, SLOT_Y));
        machineSlots = slots.size();
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, INVENTORY_X + column * 18, layout.inventoryY() + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, layout.inventoryY() + 58));
        }
    }

    /** Client side. */
    public static MachineMenu read(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        CompoundTag status = buffer.readNbt();
        if (!(inventory.player.level().getBlockEntity(pos) instanceof MachineBlockEntity machine)) {
            throw new IllegalStateException("No machine at " + pos);
        }
        if (status != null) {
            machine.loadStatus(status, buffer.registryAccess());
        }
        return new MachineMenu(id, inventory, machine, machine.getInventory().createEmpty());
    }

    public MachineBlockEntity getMachine() {
        return machine;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem(), before = stack.copy();
        boolean moved = index < machineSlots ? moveItemStackTo(stack, machineSlots, slots.size(), false) : moveItemStackTo(stack, 0, machineSlots, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return !machine.isRemoved() && stillValid(ContainerLevelAccess.create(player.level(), machine.getBlockPos()), player, machine.getBlockState().getBlock());
    }
}
