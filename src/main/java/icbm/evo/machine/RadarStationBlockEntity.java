package icbm.evo.machine;

import icbm.evo.ICBMConfig;
import icbm.evo.entity.MissileEntity;
import icbm.evo.entity.SamMissileEntity;
import icbm.evo.machine.block.RadarStationBlock;
import icbm.evo.missile.RadarMap;
import icbm.evo.radio.Radio;
import icbm.evo.radio.RadioDevice;
import icbm.evo.radio.RadioMessage;
import icbm.evo.radio.RadioNetwork;
import icbm.evo.reg.ICBMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Watches for missiles. Warns by redstone and tells launchers on its channel to shoot them down. */
public class RadarStationBlockEntity extends MachineBlockEntity implements RadioDevice {
    private static final int MAX_DOTS = 100;

    /** Missile on the screen, relative to the radar. */
    public record Dot(int x, int z, boolean incoming) {
    }

    private final MachineEnergy energy = new MachineEnergy(ICBMConfig.RADAR_CAPACITY, this::setChanged);
    private final MachineInventory inventory = new MachineInventory(this::setChanged, List.of(MachineEnergy::isBattery));
    private final Radio radio = new Radio();
    private int detectionRange = 100;
    private int triggerRange = 50;
    private boolean redstone = true;

    private final List<MissileEntity> detected = new ArrayList<>();
    private final List<MissileEntity> incoming = new ArrayList<>();
    private int cooldown;
    private int lastSignal;
    private List<Dot> dots = List.of();

    public RadarStationBlockEntity(BlockPos pos, BlockState state) {
        super(ICBMBlockEntities.RADAR_STATION.get(), pos, state);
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
        return 0;
    }

    @Override
    public MachineMenu.Layout getLayout() {
        return new MachineMenu.Layout(false, 102);
    }

    @Override
    public int getTickCost() {
        return ICBMConfig.REQUIRES_POWER.get() ? ICBMConfig.RADAR_COST.get() : 0;
    }

    @Override
    public Radio getRadio() {
        return radio;
    }

    public int getDetectionRange() {
        return detectionRange;
    }

    public int getTriggerRange() {
        return triggerRange;
    }

    public boolean isRedstoneOn() {
        return redstone;
    }

    public List<MissileEntity> getDetected() {
        return detected;
    }

    /** Missiles that are a threat. */
    public List<MissileEntity> getIncoming() {
        return incoming;
    }

    public List<Dot> getDots() {
        return dots;
    }

    public int getSignal() {
        return redstone ? Math.min(15, incoming.size()) : 0;
    }

    private void setRedstone(boolean redstone) {
        this.redstone = redstone;
        setChanged();
    }

    @Override
    public boolean use(Player player, InteractionHand hand, ItemStack stack) {
        if (stack.is(Items.REDSTONE)) {
            setRedstone(!redstone);
            player.displayClientMessage(Component.translatable("info.icbm_evo.radar.redstone." + (redstone ? "on" : "off")), true);
            return true;
        }
        return false;
    }

    @Override
    public void serverTick(ServerLevel level) {
        boolean powered = energy.consume(getTickCost());
        if (!powered) {
            detected.clear();
            incoming.clear();
        } else if (ticks % ICBMConfig.RADAR_SCAN_TICKS.get() == 0) {
            scan(level);
        }
        if (cooldown > 0) {
            cooldown--;
        }
        if (cooldown == 0 && !radio.isDisabled() && !incoming.isEmpty() && incoming.getFirst().isAlive()) {
            cooldown = ICBMConfig.RADAR_SAM_TICKS.get();
            RadioNetwork.send(level, RadioMessage.incoming(radio.getChannel(), incoming.getFirst()));
        }
        RadarStationBlock.Status status = !powered ? RadarStationBlock.Status.OFF
            : !incoming.isEmpty() ? RadarStationBlock.Status.DANGER
            : !detected.isEmpty() ? RadarStationBlock.Status.WARNING : RadarStationBlock.Status.ON;
        if (getBlockState().getValue(RadarStationBlock.STATUS) != status) {
            level.setBlock(worldPosition, getBlockState().setValue(RadarStationBlock.STATUS, status), Block.UPDATE_ALL);
        }
        if (getSignal() != lastSignal) {
            lastSignal = getSignal();
            ((RadarStationBlock) getBlockState().getBlock()).updateNeighbors(level, worldPosition);
        }
        super.serverTick(level);
    }

    private void scan(ServerLevel level) {
        detected.clear();
        incoming.clear();
        Vec3 center = Vec3.atCenterOf(worldPosition);
        for (MissileEntity missile : RadarMap.getNear(level, center, Math.min(detectionRange, ICBMConfig.RADAR_RANGE.get()))) {
            if (!(missile instanceof SamMissileEntity) && missile.tickCount > 1) {
                (isThreat(missile, center) ? incoming : detected).add(missile);
            }
        }
    }

    /** Comes closer and either is close already or is aimed at something close. */
    private boolean isThreat(MissileEntity missile, Vec3 center) {
        Vec3 pos = missile.position();
        if (pos.add(missile.getDeltaMovement()).distanceToSqr(center) >= pos.distanceToSqr(center)) {
            return false;
        }
        return pos.subtract(center).horizontalDistance() <= triggerRange
            || missile.getTarget() != null && missile.getTarget().subtract(center).horizontalDistance() <= triggerRange;
    }

    @Override
    public void change(Setting setting, String value, ServerPlayer player) {
        if (changeRadio(setting, value)) {
            return;
        }
        if (setting == Setting.TOGGLE_REDSTONE) {
            setRedstone(!redstone);
            return;
        }
        Integer number = Setting.parseInt(value);
        if (number != null && (setting == Setting.RANGE || setting == Setting.TRIGGER_RANGE)) {
            int range = Math.clamp(number, 1, ICBMConfig.RADAR_RANGE.get());
            if (setting == Setting.RANGE) {
                detectionRange = range;
            } else {
                triggerRange = range;
            }
            setChanged();
        }
    }

    // ---- data

    private void saveSettings(CompoundTag tag) {
        tag.putInt("detection_range", detectionRange);
        tag.putInt("trigger_range", triggerRange);
        tag.putBoolean("redstone", redstone);
    }

    private void loadSettings(CompoundTag tag) {
        detectionRange = Math.max(1, tag.getInt("detection_range"));
        triggerRange = Math.max(1, tag.getInt("trigger_range"));
        redstone = tag.getBoolean("redstone");
    }

    @Override
    public CompoundTag saveStatus(HolderLookup.Provider registries) {
        CompoundTag tag = super.saveStatus(registries);
        saveSettings(tag);
        List<Integer> packed = new ArrayList<>();
        for (List<MissileEntity> list : List.of(incoming, detected)) {
            for (MissileEntity missile : list) {
                if (packed.size() < MAX_DOTS * 3) {
                    packed.add(missile.getBlockX() - worldPosition.getX());
                    packed.add(missile.getBlockZ() - worldPosition.getZ());
                    packed.add(list == incoming ? 1 : 0);
                }
            }
        }
        tag.putIntArray("dots", packed);
        return tag;
    }

    @Override
    public void loadStatus(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadStatus(tag, registries);
        loadSettings(tag);
        int[] packed = tag.getIntArray("dots");
        List<Dot> found = new ArrayList<>();
        for (int i = 0; i + 2 < packed.length; i += 3) {
            found.add(new Dot(packed[i], packed[i + 1], packed[i + 2] == 1));
        }
        dots = found;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveSettings(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("detection_range")) {
            loadSettings(tag);
        }
    }
}
