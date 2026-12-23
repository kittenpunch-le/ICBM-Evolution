package icbm.evo.machine.launcher;

import icbm.evo.ICBMConfig;
import icbm.evo.machine.MachineBlockEntity;
import icbm.evo.machine.MachineEnergy;
import icbm.evo.machine.MachineInventory;
import icbm.evo.machine.MachineMenu;
import icbm.evo.missile.MissileItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** A launcher that holds one missile and a battery. */
public abstract class MissileMachineBlockEntity extends MachineBlockEntity implements Launcher, LauncherNetwork.Part {
    protected static final int MISSILE = 0, BATTERY = 1;

    protected final MachineEnergy energy = new MachineEnergy(ICBMConfig.LAUNCHER_CAPACITY, this::setChanged);
    protected final MachineInventory inventory = new MachineInventory(this::changed, List.of(this::accepts, MachineEnergy::isBattery));
    private final LauncherNetwork.Link link = new LauncherNetwork.Link(this);
    /** What clients draw on the launcher. */
    private ItemStack shownMissile = ItemStack.EMPTY;

    protected MissileMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected boolean accepts(ItemStack stack) {
        return MissileItem.isMissile(stack);
    }

    public ItemStack getMissile() {
        return level != null && level.isClientSide ? shownMissile : inventory.getStackInSlot(MISSILE);
    }

    @Override
    public LauncherNetwork.Link getLink() {
        return link;
    }

    @Override
    public MachineInventory getInventory() {
        return inventory;
    }

    @Override
    public MachineEnergy getEnergy() {
        return energy;
    }

    @Override
    public int getBatterySlot() {
        return BATTERY;
    }

    @Override
    public int getActionCost() {
        return ICBMConfig.REQUIRES_POWER.get() ? ICBMConfig.LAUNCHER_COST.get() : 0;
    }

    @Override
    public MachineMenu.Layout getLayout() {
        return new MachineMenu.Layout(true, 84);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        link.onAdded();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        link.invalidate();
    }

    /** Puts a missile in, or takes it out when sneaking with an empty hand. */
    protected boolean swapMissile(Player player, InteractionHand hand, ItemStack stack) {
        if (inventory.getStackInSlot(MISSILE).isEmpty() && accepts(stack)) {
            inventory.setStackInSlot(MISSILE, stack.copyWithCount(1));
            stack.consume(1, player);
            return true;
        }
        if (player.isSecondaryUseActive() && stack.isEmpty() && !inventory.getStackInSlot(MISSILE).isEmpty()) {
            player.setItemInHand(hand, inventory.extractItem(MISSILE, 1, false));
            return true;
        }
        return false;
    }

    @Override
    protected void saveLook(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveLook(tag, registries);
        tag.put("missile", inventory.getStackInSlot(MISSILE).saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        shownMissile = tag.contains("missile") ? ItemStack.parseOptional(registries, tag.getCompound("missile")) : shownMissile;
    }
}
