package icbm.evo.machine.launcher;

import icbm.evo.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Launcher parts that touch each other. Found by walking from part to part when somebody asks,
 * and thrown away as soon as a part comes or goes.
 */
public final class LauncherNetwork {
    /** Any block entity that belongs to a network. */
    public interface Part {
        Link getLink();
    }

    /** The connection of one part to its network. */
    public static final class Link {
        private final BlockEntity owner;
        private LauncherNetwork network;

        public Link(BlockEntity owner) {
            this.owner = owner;
        }

        public LauncherNetwork get() {
            if (network == null || !network.valid) {
                network = new LauncherNetwork(owner);
            }
            return network;
        }

        /** Call when the part is placed or loaded. */
        public void onAdded() {
            Level level = owner.getLevel();
            if (level == null || level.isClientSide) {
                return;
            }
            for (Direction side : Direction.values()) {
                if (getPart(level, owner.getBlockPos().relative(side)) instanceof Part part) {
                    part.getLink().invalidate();
                }
            }
        }

        /** Call when the part is broken or unloaded. */
        public void invalidate() {
            if (network != null) {
                network.valid = false;
                network = null;
            }
        }
    }

    private final List<Launcher> launchers = new ArrayList<>();
    private final List<MachineBlockEntity> machines = new ArrayList<>();
    private boolean valid = true;

    private LauncherNetwork(BlockEntity start) {
        Level level = start.getLevel();
        if (level == null || level.isClientSide) {
            return;
        }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockEntity> open = new ArrayDeque<>();
        seen.add(start.getBlockPos());
        open.add(start);
        while (!open.isEmpty()) {
            BlockEntity tile = open.poll();
            ((Part) tile).getLink().network = this;
            if (tile instanceof Launcher launcher) {
                launchers.add(launcher);
                machines.add((MachineBlockEntity) tile);
            }
            for (Direction side : Direction.values()) {
                BlockPos pos = tile.getBlockPos().relative(side);
                if (!seen.contains(pos) && getPart(level, pos) instanceof BlockEntity next) {
                    seen.add(pos);
                    open.add(next);
                }
            }
        }
    }

    private static BlockEntity getPart(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof BlockEntity tile && tile instanceof Part && !tile.isRemoved() ? tile : null;
    }

    /** Power that comes in per tick, all launchers together. */
    public int getInput() {
        return machines.stream().mapToInt(MachineBlockEntity::getInput).sum();
    }

    public List<Launcher> getLaunchers() {
        return launchers;
    }

    /** Fires everything. Returns how many missiles are on their way. */
    public int launch(LaunchOrder order) {
        int launched = 0;
        // Copied, because a launch can blow up parts
        for (Launcher launcher : List.copyOf(launchers)) {
            if (!launcher.launch(order).blocking()) {
                launched++;
            }
        }
        return launched;
    }

    /** Power of all launchers a part is connected to. Shares out what it gets. */
    public record Energy(Link link) implements IEnergyStorage {
        @Override
        public int receiveEnergy(int max, boolean simulate) {
            List<MachineBlockEntity> machines = link.get().machines;
            int received = 0;
            for (int i = 0; i < machines.size() && received < max; i++) {
                int left = max - received;
                int share = Math.min(left, left / (machines.size() - i) + 1);
                received += machines.get(i).getEnergy().receiveEnergy(share, simulate);
            }
            return received;
        }

        @Override
        public int extractEnergy(int max, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return link.get().machines.stream().mapToInt(m -> m.getEnergy().getEnergyStored()).sum();
        }

        @Override
        public int getMaxEnergyStored() {
            return link.get().machines.stream().mapToInt(m -> m.getEnergy().getMaxEnergyStored()).sum();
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

    /** Slots of all launchers a part is connected to. */
    public record Items(Link link) implements IItemHandler {
        private static final int SLOTS_EACH = 2;

        private IItemHandler at(int slot) {
            List<MachineBlockEntity> machines = link.get().machines;
            int index = slot / SLOTS_EACH;
            return slot >= 0 && index < machines.size() ? machines.get(index).getInventory() : null;
        }

        @Override
        public int getSlots() {
            return link.get().machines.size() * SLOTS_EACH;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            IItemHandler items = at(slot);
            return items == null ? ItemStack.EMPTY : items.getStackInSlot(slot % SLOTS_EACH);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            IItemHandler items = at(slot);
            return items == null ? stack : items.insertItem(slot % SLOTS_EACH, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            IItemHandler items = at(slot);
            return items == null ? ItemStack.EMPTY : items.extractItem(slot % SLOTS_EACH, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            IItemHandler items = at(slot);
            return items != null && items.isItemValid(slot % SLOTS_EACH, stack);
        }
    }
}
