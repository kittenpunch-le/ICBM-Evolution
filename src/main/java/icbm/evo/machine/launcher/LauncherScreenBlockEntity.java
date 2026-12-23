package icbm.evo.machine.launcher;

import icbm.evo.item.RadarGunItem;
import icbm.evo.machine.MachineBlockEntity;
import icbm.evo.machine.MachineEnergy;
import icbm.evo.machine.MachineInventory;
import icbm.evo.machine.MachineMenu;
import icbm.evo.machine.Setting;
import icbm.evo.radio.Radio;
import icbm.evo.radio.RadioDevice;
import icbm.evo.radio.RadioMessage;
import icbm.evo.radio.RadioNetwork;
import icbm.evo.reg.ICBMBlockEntities;
import icbm.evo.util.GpsData;
import icbm.evo.util.VecCodecs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.energy.IEnergyStorage;

import javax.annotation.Nullable;
import java.util.List;

/** Aims and fires all launchers on its network. */
public class LauncherScreenBlockEntity extends MachineBlockEntity implements LauncherNetwork.Part, RadioDevice, RadioNetwork.Receiver, ScreenStatus.Holder, ScreenStatus.Targeted {
    private static final int REDSTONE_INTERVAL = 3, STATUS_INTERVAL = 5, MAX_ERRORS = 5;

    private final LauncherNetwork.Link link = new LauncherNetwork.Link(this);
    private final IEnergyStorage energy = new LauncherNetwork.Energy(link);
    private final MachineInventory inventory = new MachineInventory(this::setChanged, List.of(MachineEnergy::isBattery));
    private final Radio radio = new Radio();
    @Nullable
    private Vec3 target;
    private float inaccuracy;
    private ScreenStatus status = ScreenStatus.UNKNOWN;

    public LauncherScreenBlockEntity(BlockPos pos, BlockState state) {
        super(ICBMBlockEntities.LAUNCHER_SCREEN.get(), pos, state);
    }

    @Override
    public LauncherNetwork.Link getLink() {
        return link;
    }

    @Override
    public MachineInventory getInventory() {
        return inventory;
    }

    /** The screen itself needs no power. Its battery charges the launchers. */
    @Override
    public IEnergyStorage getEnergy() {
        return energy;
    }

    @Override
    public int getInput() {
        return link.get().getInput();
    }

    @Override
    public int getBatterySlot() {
        return 0;
    }

    @Override
    public MachineMenu.Layout getLayout() {
        return new MachineMenu.Layout(false, 84);
    }

    @Override
    public Radio getRadio() {
        return radio;
    }

    @Nullable
    @Override
    public Vec3 getTarget() {
        return target;
    }

    public void setTarget(@Nullable Vec3 target) {
        this.target = target;
        setChanged();
        refresh();
    }

    public float getInaccuracy() {
        return inaccuracy;
    }

    @Override
    public ScreenStatus getScreenStatus() {
        return status;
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

    @Override
    public boolean use(Player player, InteractionHand hand, ItemStack stack) {
        return RadarGunItem.transfer(stack, player, this::aim);
    }

    private void aim(GpsData gps) {
        setTarget(gps.pos());
    }

    @Override
    public void serverTick(ServerLevel level) {
        super.serverTick(level);
        if (ticks % STATUS_INTERVAL == 0) {
            refresh();
        }
        if (ticks % REDSTONE_INTERVAL == 0 && level.getDirectSignalTo(worldPosition) > 0) {
            launch(null, null);
        }
    }

    private void refresh() {
        List<Launcher> launchers = link.get().getLaunchers();
        inaccuracy = 0;
        if (launchers.isEmpty()) {
            status = new ScreenStatus(Component.translatable("info.icbm_evo.launcher.error.network.launchers"), false);
            return;
        }
        LaunchOrder order = LaunchOrder.at(target, null);
        List<LaunchStatus> errors = launchers.stream().map(l -> l.check(order)).filter(LaunchStatus::blocking).toList();
        if (target != null) {
            launchers.forEach(l -> inaccuracy = Math.max(inaccuracy, l.getInaccuracy(target, launchers.size())));
        }
        if (errors.isEmpty()) {
            status = ScreenStatus.of(LaunchStatus.READY);
            return;
        }
        MutableComponent text = Component.translatable("info.icbm_evo.launcher.error.missile.multi", errors.size(), launchers.size());
        errors.stream().limit(MAX_ERRORS).forEach(e -> text.append("\n  ").append(e.message()));
        status = new ScreenStatus(text, false);
    }

    /** Fires every launcher that is ready. Returns false if none was. */
    public boolean launch(@Nullable Entity cause, @Nullable RadioMessage message) {
        LauncherNetwork network = link.get();
        int count = network.getLaunchers().size();
        LaunchOrder order = message == null ? new LaunchOrder(target, count, cause, null) : LaunchOrder.from(message, target, count);
        boolean launched = network.launch(order) > 0;
        refresh();
        return launched;
    }

    @Override
    public void onRadioMessage(RadioMessage message) {
        if (!radio.hears(message)) {
            return;
        }
        if (message.target() != null) {
            setTarget(message.target());
            if (!message.trigger()) {
                message.reply().accept(Component.translatable("radio.icbm_evo.target.set", GpsData.format(target.x), GpsData.format(target.y), GpsData.format(target.z)));
            }
        }
        if (message.trigger()) {
            if (launch(message.cause(), message) && target != null) {
                message.reply().accept(Component.translatable("radio.icbm_evo.launch.success", GpsData.format(target.x), GpsData.format(target.y), GpsData.format(target.z),
                    GpsData.format(target.distanceTo(Vec3.atCenterOf(worldPosition)))));
            } else {
                message.reply().accept(Component.translatable("radio.icbm_evo.launch.failed"));
            }
        }
    }

    @Override
    public void change(Setting setting, String value, ServerPlayer player) {
        if (changeRadio(setting, value)) {
            return;
        }
        if (setting == Setting.TARGET) {
            Vec3 position = Setting.parsePosition(value);
            if (position != null) {
                setTarget(position);
            }
        } else if (setting == Setting.LAUNCH) {
            launch(player, null);
        }
    }

    @Override
    public CompoundTag saveStatus(HolderLookup.Provider registries) {
        CompoundTag tag = super.saveStatus(registries);
        VecCodecs.put(tag, "target", target);
        tag.putFloat("inaccuracy", inaccuracy);
        status.save(tag, registries);
        return tag;
    }

    @Override
    public void loadStatus(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadStatus(tag, registries);
        target = VecCodecs.get(tag, "target");
        inaccuracy = tag.getFloat("inaccuracy");
        status = ScreenStatus.load(tag, registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        VecCodecs.put(tag, "target", target);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        target = VecCodecs.get(tag, "target");
    }
}
