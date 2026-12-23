package icbm.evo.machine;

import icbm.evo.reg.ICBMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;

import javax.annotation.Nullable;

/** Draws the turning coil, and passes power and items on to the tower it stands on. */
public class EmpExtenderBlockEntity extends BlockEntity implements IEnergyStorage, IItemHandler {
    public EmpExtenderBlockEntity(BlockPos pos, BlockState state) {
        super(ICBMBlockEntities.EMP_TOWER_EXTENDER.get(), pos, state);
    }

    // Looked up every time, because others hold on to this while the tower comes and goes
    @Nullable
    public EmpTowerBlockEntity getTower() {
        return level == null ? null : EmpTowerBlockEntity.findBelow(level, worldPosition);
    }

    // ---- power

    @Override
    public int receiveEnergy(int max, boolean simulate) {
        return getTower() instanceof EmpTowerBlockEntity tower ? tower.getEnergy().receiveEnergy(max, simulate) : 0;
    }

    @Override
    public int extractEnergy(int max, boolean simulate) {
        return 0;
    }

    @Override
    public int getEnergyStored() {
        return getTower() instanceof EmpTowerBlockEntity tower ? tower.getEnergy().getEnergyStored() : 0;
    }

    @Override
    public int getMaxEnergyStored() {
        return getTower() instanceof EmpTowerBlockEntity tower ? tower.getEnergy().getMaxEnergyStored() : 0;
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return true;
    }

    // ---- items

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return getTower() instanceof EmpTowerBlockEntity tower ? tower.getInventory().getStackInSlot(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return getTower() instanceof EmpTowerBlockEntity tower ? tower.getInventory().insertItem(slot, stack, simulate) : stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return getTower() instanceof EmpTowerBlockEntity tower ? tower.getInventory().extractItem(slot, amount, simulate) : ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return getTower() instanceof EmpTowerBlockEntity tower && tower.getInventory().isItemValid(slot, stack);
    }
}
