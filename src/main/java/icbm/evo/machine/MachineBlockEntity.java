package icbm.evo.machine;

import icbm.evo.blast.BlastEmp;
import icbm.evo.blast.EmpReceiver;
import icbm.evo.network.MachineStatusPayload;
import icbm.evo.radio.RadioDevice;
import icbm.evo.radio.RadioNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;

/** Shared parts of the machines: saving, power, slots and keeping open screens up to date. */
public abstract class MachineBlockEntity extends BlockEntity implements MenuProvider, EmpReceiver {
    private static final int STATUS_INTERVAL = 3, INPUT_INTERVAL = 20;

    protected int ticks;
    private boolean sendUpdate;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public abstract MachineInventory getInventory();

    /** What the power bar shows. */
    public abstract IEnergyStorage getEnergy();

    public abstract int getBatterySlot();

    /** Applies a change from the screen. The value comes from the client and cannot be trusted. */
    public abstract void change(Setting setting, String value, ServerPlayer player);

    /** Slots left of the battery and where the player inventory starts. */
    public abstract MachineMenu.Layout getLayout();

    /** Power that comes in per tick. */
    public int getInput() {
        return getEnergy() instanceof MachineEnergy energy ? energy.getInput() : 0;
    }

    public int getTickCost() {
        return 0;
    }

    public int getActionCost() {
        return 0;
    }

    /** Handles a click with an item. Return true to keep the screen closed. */
    public boolean use(Player player, InteractionHand hand, ItemStack stack) {
        return false;
    }

    // ---- ticking

    public void serverTick(ServerLevel level) {
        ticks++;
        ItemStack battery = getInventory().getStackInSlot(getBatterySlot());
        if (!battery.isEmpty()) {
            MachineEnergy.discharge(battery, getEnergy());
        }
        if (ticks % INPUT_INTERVAL == 0 && getEnergy() instanceof MachineEnergy energy) {
            energy.measureInput(INPUT_INTERVAL);
        }
        if (ticks % STATUS_INTERVAL == 0) {
            MachineStatusPayload payload = null;
            for (ServerPlayer player : level.players()) {
                if (player.containerMenu instanceof MachineMenu menu && menu.getMachine() == this) {
                    payload = payload == null ? new MachineStatusPayload(worldPosition, saveStatus(level.registryAccess())) : payload;
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
        }
        if (sendUpdate) {
            sendUpdate = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public void clientTick() {
        ticks++;
    }

    /** Saves the machine and, on the next tick, tells everyone nearby what it looks like. */
    protected void changed() {
        setChanged();
        sendUpdate = true;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this instanceof RadioNetwork.Receiver receiver && level != null) {
            RadioNetwork.add(level, receiver);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this instanceof RadioNetwork.Receiver receiver && level != null) {
            RadioNetwork.remove(level, receiver);
        }
    }

    @Override
    public void onEmp(BlastEmp emp, Vec3 at) {
        if (getEnergy() instanceof MachineEnergy energy) {
            energy.set(0);
        }
    }

    /** For settings every machine with a radio has. Returns true if it was one of those. */
    protected boolean changeRadio(Setting setting, String value) {
        if (this instanceof RadioDevice device) {
            if (setting == Setting.CHANNEL) {
                device.getRadio().setChannel(value.trim());
                setChanged();
                return true;
            } else if (setting == Setting.TOGGLE_RADIO) {
                device.getRadio().setDisabled(!device.getRadio().isDisabled());
                setChanged();
                return true;
            }
        }
        return false;
    }

    // ---- data

    /** Written to disk. */
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", getInventory().serializeNBT(registries));
        if (getEnergy() instanceof MachineEnergy energy) {
            tag.putInt("energy", energy.getEnergyStored());
        }
        if (this instanceof RadioDevice device) {
            tag.put("radio", device.getRadio().save());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("inventory")) {
            getInventory().deserializeNBT(registries, tag.getCompound("inventory"));
        }
        if (getEnergy() instanceof MachineEnergy energy && tag.contains("energy")) {
            energy.load(tag.getInt("energy"));
        }
        if (this instanceof RadioDevice device && tag.contains("radio")) {
            device.getRadio().load(tag.getCompound("radio"));
        }
    }

    /** Sent to players who have the screen open. */
    public CompoundTag saveStatus(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("status_energy", getEnergy().getEnergyStored());
        tag.putInt("status_capacity", getEnergy().getMaxEnergyStored());
        tag.putInt("status_input", getInput());
        if (this instanceof RadioDevice device) {
            tag.put("radio", device.getRadio().save());
        }
        return tag;
    }

    public void loadStatus(CompoundTag tag, HolderLookup.Provider registries) {
        shownEnergy = tag.getInt("status_energy");
        shownCapacity = tag.getInt("status_capacity");
        shownInput = tag.getInt("status_input");
        if (this instanceof RadioDevice device) {
            device.getRadio().load(tag.getCompound("radio"));
        }
    }

    // What the server last said, for the screen
    private int shownEnergy, shownCapacity, shownInput;

    public int getShownInput() {
        return shownInput;
    }

    public int getShownEnergy() {
        return shownEnergy;
    }

    public int getShownCapacity() {
        return shownCapacity;
    }

    /** Sent to everyone who can see the machine. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveLook(tag, registries);
        return tag;
    }

    protected void saveLook(CompoundTag tag, HolderLookup.Provider registries) {
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ---- menu

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(id, inventory, this, getInventory());
    }

    public void open(ServerPlayer player) {
        player.openMenu(this, buffer -> {
            buffer.writeBlockPos(worldPosition);
            buffer.writeNbt(saveStatus(player.registryAccess()));
        });
    }
}
