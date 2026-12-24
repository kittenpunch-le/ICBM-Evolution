package icbm.evo.machine.launcher;

import icbm.evo.ICBMConfig;
import icbm.evo.entity.MissileEntity;
import icbm.evo.item.RadarGunItem;
import icbm.evo.machine.Setting;
import icbm.evo.missile.FlightLogic;
import icbm.evo.missile.MissileItem;
import icbm.evo.radio.Radio;
import icbm.evo.radio.RadioDevice;
import icbm.evo.radio.RadioMessage;
import icbm.evo.radio.RadioNetwork;
import icbm.evo.reg.ICBMBlockEntities;
import icbm.evo.util.GpsData;
import icbm.evo.util.VecCodecs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** Turns towards its target and fires missiles straight at it. */
public class CruiseLauncherBlockEntity extends MissileMachineBlockEntity implements RadioDevice, RadioNetwork.Receiver, ScreenStatus.Holder, ScreenStatus.Targeted {
    /** Height of the pivot the missile sits on. */
    public static final double HOLDER_HEIGHT = 2.75;
    private static final int REDSTONE_INTERVAL = 40;
    private static final double MIN_RANGE = 20;
    private static final float TURN_SPEED = 5, AIM_TOLERANCE = 0.01F;

    private final Radio radio = new Radio();
    @Nullable
    private Vec3 target;
    private float yaw, pitch, wantedYaw, wantedPitch, lastYaw, lastPitch;
    /** Launch that waits until the launcher has turned. */
    @Nullable
    private LaunchOrder queued;
    private boolean aimKnown;
    private ScreenStatus status = ScreenStatus.UNKNOWN;

    public CruiseLauncherBlockEntity(BlockPos pos, BlockState state) {
        super(ICBMBlockEntities.CRUISE_LAUNCHER.get(), pos, state);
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

    @Override
    public ScreenStatus getScreenStatus() {
        return status;
    }

    private Vec3 getHolder() {
        return Vec3.atLowerCornerWithOffset(worldPosition, 0.5, HOLDER_HEIGHT, 0.5);
    }

    public void setTarget(@Nullable Vec3 target) {
        if (java.util.Objects.equals(target, this.target)) {
            return;
        }
        this.target = target;
        updateAim();
        changed();
    }

    private void updateAim() {
        if (target == null) {
            wantedYaw = 0;
            wantedPitch = 0;
            return;
        }
        Vec3 path = target.subtract(getHolder());
        wantedYaw = (float) (Mth.atan2(path.x, path.z) * Mth.RAD_TO_DEG);
        wantedPitch = (float) (Mth.atan2(path.y, path.horizontalDistance()) * Mth.RAD_TO_DEG);
    }

    private void turn() {
        lastYaw = yaw;
        lastPitch = pitch;
        yaw = Mth.wrapDegrees(Mth.approachDegrees(yaw, wantedYaw, TURN_SPEED));
        pitch = Mth.approachDegrees(pitch, wantedPitch, TURN_SPEED);
    }

    public float getYaw(float partialTick) {
        return Mth.rotLerp(partialTick, lastYaw, yaw);
    }

    public float getPitch(float partialTick) {
        return Mth.lerp(partialTick, lastPitch, pitch);
    }

    private boolean isAimed() {
        return Math.abs(Mth.degreesDifference(yaw, wantedYaw)) <= AIM_TOLERANCE && Math.abs(pitch - wantedPitch) <= AIM_TOLERANCE;
    }

    @Override
    public boolean use(Player player, InteractionHand hand, ItemStack stack) {
        return RadarGunItem.transfer(stack, player, gps -> setTarget(gps.pos()));
    }

    @Override
    public void clientTick() {
        super.clientTick();
        turn();
    }

    @Override
    public void serverTick(ServerLevel level) {
        super.serverTick(level);
        turn();
        if (ticks % REDSTONE_INTERVAL == 0 && queued == null && isPowered(level)) {
            queued = LaunchOrder.at(target, null);
        }
        if (queued != null && isAimed()) {
            LaunchOrder order = queued;
            queued = null;
            launch(order);
        }
    }

    private boolean isPowered(ServerLevel level) {
        for (Direction side : Direction.values()) {
            if (level.getSignal(worldPosition.relative(side), side) > 1) {
                return true;
            }
        }
        return false;
    }

    /** The missile needs room to turn and leave. */
    private boolean hasSpace() {
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-1, 1, -1), worldPosition.offset(1, 3, 1))) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) {
                VoxelShape shape = state.getCollisionShape(level, pos);
                if (!shape.isEmpty() && shape.max(Direction.Axis.Y) >= 0.5) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public LaunchStatus check(LaunchOrder order) {
        if (order.target() == null) {
            return LaunchStatus.NO_TARGET;
        }
        if (order.target().distanceTo(Vec3.atCenterOf(worldPosition)) < MIN_RANGE) {
            return LaunchStatus.TOO_CLOSE;
        }
        if (!energy.has(getActionCost())) {
            return LaunchStatus.NO_POWER;
        }
        if (queued != null) {
            return LaunchStatus.AIMING;
        }
        if (inventory.getStackInSlot(MISSILE).isEmpty()) {
            return LaunchStatus.NO_MISSILE;
        }
        return hasSpace() ? LaunchStatus.READY : LaunchStatus.NO_SPACE;
    }

    @Override
    public LaunchStatus launch(LaunchOrder order) {
        LaunchStatus check = check(order);
        if (check.blocking() || !(level instanceof ServerLevel)) {
            return check;
        }
        setTarget(order.target());
        if (!isAimed()) {
            queued = order;
            return new LaunchStatus(LaunchStatus.AIMING.message(), false);
        }
        ItemStack stack = inventory.getStackInSlot(MISSILE);
        MissileEntity missile = ((MissileItem) stack.getItem()).createMissile(level, stack);
        order.brief(missile);
        missile.setPos(getHolder());
        missile.setTarget(order.target());
        missile.setFlightLogic(new FlightLogic.Direct(ICBMConfig.MISSILE_CRUISE_FUEL.get()));
        missile.launch();
        if (!level.addFreshEntity(missile)) {
            return LaunchStatus.SPAWN_FAILED;
        }
        inventory.setStackInSlot(MISSILE, ItemStack.EMPTY);
        energy.consume(getActionCost());
        return LaunchStatus.LAUNCHED;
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
            if (queued != null) {
                message.reply().accept(LaunchStatus.AIMING.message());
                return;
            }
            LaunchStatus result = launch(LaunchOrder.from(message, target, 1));
            message.reply().accept(result.blocking() ? result.message() : Component.translatable("radio.icbm_evo.launch.triggered"));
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
            launch(LaunchOrder.at(target, player));
        }
    }

    // ---- data

    @Override
    public CompoundTag saveStatus(HolderLookup.Provider registries) {
        CompoundTag tag = super.saveStatus(registries);
        ScreenStatus.of(check(LaunchOrder.at(target, null))).save(tag, registries);
        return tag;
    }

    @Override
    public void loadStatus(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadStatus(tag, registries);
        status = ScreenStatus.load(tag, registries);
    }

    @Override
    protected void saveLook(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveLook(tag, registries);
        VecCodecs.put(tag, "target", target);
        tag.putFloat("yaw", yaw);
        tag.putFloat("pitch", pitch);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        VecCodecs.put(tag, "target", target);
        tag.putFloat("yaw", yaw);
        tag.putFloat("pitch", pitch);
        if (queued != null) {
            tag.put("queued", queued.save());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        target = VecCodecs.get(tag, "target");
        updateAim();
        // Clients turn by themselves after the first update, or the launcher would jump
        if (!aimKnown) {
            aimKnown = true;
            yaw = lastYaw = tag.getFloat("yaw");
            pitch = lastPitch = tag.getFloat("pitch");
        }
        if (tag.contains("queued")) {
            queued = LaunchOrder.load(tag.getCompound("queued"));
        }
    }
}
