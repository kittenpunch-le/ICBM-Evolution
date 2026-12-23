package icbm.evo.machine;

import icbm.evo.ICBMConfig;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.function.IntSupplier;

/** Power buffer of a machine. Cables can fill it but not drain it. */
public class MachineEnergy implements IEnergyStorage {
    private final IntSupplier capacity;
    private final Runnable onChange;
    private int stored;
    private long received;
    private int input;

    public MachineEnergy(IntSupplier capacity, Runnable onChange) {
        this.capacity = capacity;
        this.onChange = onChange;
    }

    /** Uses power. Returns false and takes nothing if there is not enough. Always works when machines need no power. */
    public boolean consume(int amount) {
        if (!has(amount)) {
            return false;
        }
        if (ICBMConfig.REQUIRES_POWER.get()) {
            set(stored - amount);
        }
        return true;
    }

    public boolean has(int amount) {
        return !ICBMConfig.REQUIRES_POWER.get() || stored >= amount;
    }

    public void set(int amount) {
        int next = Math.clamp(amount, 0, getMaxEnergyStored());
        if (next != stored) {
            stored = next;
            onChange.run();
        }
    }

    /** Restores a saved amount. The capacity may not be known yet, so it is not checked. */
    void load(int amount) {
        stored = Math.max(0, amount);
    }

    public void dischargeFrom(ItemStack stack) {
        if (canReceive()) {
            discharge(stack, this);
        }
    }

    static void discharge(ItemStack stack, IEnergyStorage into) {
        int room = into.receiveEnergy(Integer.MAX_VALUE, true);
        IEnergyStorage battery = room <= 0 || stack.isEmpty() ? null : stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (battery != null) {
            into.receiveEnergy(battery.extractEnergy(room, false), false);
        }
    }

    public static boolean isBattery(ItemStack stack) {
        IEnergyStorage battery = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        return battery != null && battery.canExtract();
    }

    @Override
    public int receiveEnergy(int max, boolean simulate) {
        int added = canReceive() ? Math.clamp(getMaxEnergyStored() - (long) stored, 0, Math.max(0, max)) : 0;
        if (!simulate && added > 0) {
            received += added;
            set(stored + added);
        }
        return added;
    }

    /** Power that came in per tick, on average over the last interval. */
    public int getInput() {
        return input;
    }

    void measureInput(int interval) {
        input = (int) Math.min(Integer.MAX_VALUE, (received + interval - 1) / interval);
        received = 0;
    }

    @Override
    public int extractEnergy(int max, boolean simulate) {
        return 0;
    }

    @Override
    public int getEnergyStored() {
        return stored;
    }

    @Override
    public int getMaxEnergyStored() {
        return capacity.getAsInt();
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return true;
    }
}
