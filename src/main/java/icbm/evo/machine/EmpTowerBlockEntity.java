package icbm.evo.machine;

import icbm.evo.ICBMConfig;
import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.Explosive;
import icbm.evo.machine.launcher.ScreenStatus;
import icbm.evo.radio.Radio;
import icbm.evo.radio.RadioDevice;
import icbm.evo.radio.RadioMessage;
import icbm.evo.radio.RadioNetwork;
import icbm.evo.reg.ICBMBlockEntities;
import icbm.evo.reg.ICBMBlocks;
import icbm.evo.reg.ICBMSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/** Charges up and lets off an EMP. Extenders stacked on top give it more reach. */
public class EmpTowerBlockEntity extends MachineBlockEntity implements RadioDevice, RadioNetwork.Receiver, ScreenStatus.Holder {
    private static final float ROTATION_SPEED = 15;
    private static final int STRUCTURE_INTERVAL = 5;
    /** Clients hear about the charge in steps, not on every bit of power. */
    private static final int CHARGE_STEPS = 20;

    private final MachineEnergy energy = new MachineEnergy(() -> getActionCost() + getTickCost() * ICBMConfig.EMP_TOWER_COST_TICK_CAP.get(), this::setChanged) {
        @Override
        public boolean canReceive() {
            return cooldown <= 0;
        }

        @Override
        public int receiveEnergy(int max, boolean simulate) {
            return super.receiveEnergy(Math.min(max, ICBMConfig.EMP_TOWER_INPUT.get()), simulate);
        }
    };
    private final MachineInventory inventory = new MachineInventory(this::setChanged, List.of(MachineEnergy::isBattery));
    private final Radio radio = new Radio();
    private int range = 60;
    private int cooldown;
    private int extenders;

    private int sentCharge = -1;
    private float shownCharge;
    private float rotation, lastRotation;
    private ScreenStatus status = ScreenStatus.UNKNOWN;

    public EmpTowerBlockEntity(BlockPos pos, BlockState state) {
        super(ICBMBlockEntities.EMP_TOWER.get(), pos, state);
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
        return new MachineMenu.Layout(false, 84);
    }

    @Override
    public Radio getRadio() {
        return radio;
    }

    public int getRange() {
        return range;
    }

    public int getMaxRange() {
        return ICBMConfig.EMP_TOWER_RANGE.get() + extenders * ICBMConfig.EMP_TOWER_BONUS.get();
    }

    @Override
    public int getActionCost() {
        return ICBMConfig.REQUIRES_POWER.get() ? range * range * ICBMConfig.EMP_TOWER_COST_AREA.get() : 0;
    }

    @Override
    public int getTickCost() {
        return ICBMConfig.REQUIRES_POWER.get() ? range * ICBMConfig.EMP_TOWER_COST_TICK.get() : 0;
    }

    public boolean isReady() {
        return cooldown <= 0 && energy.has(getActionCost());
    }

    /** From 0 to 1. */
    public float getCharge() {
        if (level != null && level.isClientSide) {
            return shownCharge;
        }
        return getActionCost() == 0 ? 1 : Mth.clamp(energy.getEnergyStored() / (float) getActionCost(), 0, 1);
    }

    /** Turn of the coils in degrees. */
    public float getRotation(float partialTick) {
        return Mth.rotLerp(partialTick, lastRotation, rotation);
    }

    @Override
    public ScreenStatus getScreenStatus() {
        return status;
    }

    /** Finds the tower that an extender is part of. */
    @Nullable
    public static EmpTowerBlockEntity findBelow(net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        BlockPos below = pos.below();
        while (level.getBlockState(below).is(ICBMBlocks.EMP_TOWER_EXTENDER)) {
            below = below.below();
        }
        return level.getBlockEntity(below) instanceof EmpTowerBlockEntity tower ? tower : null;
    }

    private void updateStructure() {
        extenders = 0;
        while (level.getBlockState(worldPosition.above(extenders + 1)).is(ICBMBlocks.EMP_TOWER_EXTENDER)) {
            extenders++;
        }
    }

    // ---- ticking

    @Override
    public void serverTick(ServerLevel level) {
        super.serverTick(level);
        RandomSource random = level.random;
        if (ticks % STRUCTURE_INTERVAL == 0) {
            updateStructure();
            if (range > getMaxRange()) {
                range = getMaxRange();
                setChanged();
            }
        }
        energy.consume(getTickCost());
        if (cooldown > 0) {
            cooldown--;
            if (ticks % 10 == random.nextInt(10)) {
                level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5F, random.nextFloat() * 0.15F + 0.6F);
            }
        } else if (isReady()) {
            if (ticks % 20 == 0) {
                Vec3 center = Vec3.atCenterOf(worldPosition);
                ICBMSounds.play(level, center.x, center.y, center.z, ICBMSounds.MACHINE_HUM, 0.5F, 0.5F + 0.5F * getCharge());
            }
            if (level.getDirectSignalTo(worldPosition) > 0) {
                fire(null);
            }
        }
        int charge = (int) (getCharge() * CHARGE_STEPS);
        if (charge != sentCharge) {
            sentCharge = charge;
            changed();
        }
    }

    @Override
    public void clientTick() {
        super.clientTick();
        if (ticks % STRUCTURE_INTERVAL == 0) {
            updateStructure();
        }
        lastRotation = rotation;
        if (cooldown > 0) {
            cooldown--;
            if (ticks % STRUCTURE_INTERVAL == 0) {
                for (int i = 0; i <= extenders; i++) {
                    spawnSmoke(level.random, i);
                }
            }
        } else {
            rotation = Mth.wrapDegrees(rotation + shownCharge * ROTATION_SPEED);
        }
    }

    /** Steams from a random side of the coil. */
    private void spawnSmoke(RandomSource random, int height) {
        double angle = Math.toRadians(rotation + 45 + random.nextInt(4) * 90);
        double along = (random.nextFloat() - 0.5) * 7 / 16, out = 3.5 / 16;
        level.addParticle(ParticleTypes.SMOKE,
            worldPosition.getX() + 0.5 + Math.sin(angle) * out + Math.cos(angle) * along,
            worldPosition.getY() + height + 0.425 + random.nextFloat() * 9 / 16,
            worldPosition.getZ() + 0.5 + Math.cos(angle) * out - Math.sin(angle) * along, 0, 0, 0);
    }

    public boolean fire(@Nullable Entity cause) {
        if (!isReady() || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        double normal = Math.max(1, ICBMConfig.EMP_SIZE.get());
        int cost = getActionCost();
        if (!Explosive.EMP.detonate(BlastContext.at(serverLevel, Vec3.atCenterOf(worldPosition)).from(null, cause).scaled((float) (range / normal)))) {
            return false;
        }
        energy.consume(cost);
        cooldown = ICBMConfig.EMP_TOWER_COOLDOWN.get();
        changed();
        return true;
    }

    /** Its own blast does not empty it beyond the cost of firing. */
    @Override
    public void onEmp(icbm.evo.blast.BlastEmp emp, Vec3 at) {
        if (emp.getPos().distanceToSqr(Vec3.atCenterOf(worldPosition)) > 0.01) {
            super.onEmp(emp, at);
        }
    }

    @Override
    public boolean empReachesItems() {
        return false;
    }

    @Override
    public void onRadioMessage(RadioMessage message) {
        if (!radio.hears(message) || !message.trigger()) {
            return;
        }
        if (message.incoming() != null && message.incoming().position().distanceTo(Vec3.atCenterOf(worldPosition)) >= range) {
            return;
        }
        if (fire(message.cause())) {
            message.reply().accept(Component.translatable("info.icbm_evo.emp_tower.fired"));
        }
    }

    @Override
    public void change(Setting setting, String value, ServerPlayer player) {
        if (changeRadio(setting, value)) {
            return;
        }
        if (setting == Setting.LAUNCH) {
            fire(player);
        } else if (setting == Setting.RANGE) {
            Integer number = Setting.parseInt(value);
            if (number != null) {
                range = Math.clamp(number, 1, getMaxRange());
                changed();
            }
        }
    }

    // ---- data

    private ScreenStatus createStatus() {
        String key = "gui.icbm_evo.emp_tower.";
        if (cooldown > 0) {
            float cooled = 100 - cooldown * 100F / Math.max(1, ICBMConfig.EMP_TOWER_COOLDOWN.get());
            return new ScreenStatus(Component.translatable(key + "cooling", String.format(Locale.ROOT, "%.2f%%", cooled)), false);
        }
        if (!isReady()) {
            return new ScreenStatus(Component.translatable(key + "power", String.format(Locale.ROOT, "%.2f%%", getCharge() * 100)), false);
        }
        return new ScreenStatus(Component.translatable(key + "ready"), true);
    }

    @Override
    public CompoundTag saveStatus(HolderLookup.Provider registries) {
        CompoundTag tag = super.saveStatus(registries);
        tag.putInt("range", range);
        createStatus().save(tag, registries);
        return tag;
    }

    @Override
    public void loadStatus(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadStatus(tag, registries);
        range = tag.getInt("range");
        status = ScreenStatus.load(tag, registries);
    }

    @Override
    protected void saveLook(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveLook(tag, registries);
        tag.putFloat("charge", getCharge());
        tag.putInt("cooldown", cooldown);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("range", range);
        tag.putInt("cooldown", cooldown);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        range = tag.contains("range") ? Math.max(1, tag.getInt("range")) : range;
        cooldown = tag.getInt("cooldown");
        shownCharge = tag.getFloat("charge");
    }
}
