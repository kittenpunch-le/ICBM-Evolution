package icbm.evo.machine.launcher;

import icbm.evo.ICBMConfig;
import icbm.evo.entity.MissileEntity;
import icbm.evo.entity.PlayerSeatEntity;
import icbm.evo.machine.Setting;
import icbm.evo.missile.FlightLogic;
import icbm.evo.missile.MissileItem;
import icbm.evo.reg.ICBMBlockEntities;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** Launch pad. Fires where a screen on the same network tells it to. */
public class LauncherBaseBlockEntity extends MissileMachineBlockEntity implements PlayerSeatEntity.Host {
    private static final int WARMUP = 40, SEAT_INTERVAL = 3;
    private static final double MIN_RANGE = 10, SLOW_CLIMB = 2, BURST_HEIGHT = 2;
    private static final int MAX_LOCK_HEIGHT = 1000, MAX_DELAY = 72000;

    private int lockHeight = 3;
    private int groupId = -1;
    private int groupIndex = -1;
    private int firingDelay;
    @Nullable
    private Direction seatSide;

    /** Launch that waits for the firing delay. */
    @Nullable
    private LaunchOrder queued;
    private int countdown;
    @Nullable
    private PlayerSeatEntity seat;

    public LauncherBaseBlockEntity(BlockPos pos, BlockState state) {
        super(ICBMBlockEntities.LAUNCHER_BASE.get(), pos, state);
    }

    public Direction getDirection() {
        return getBlockState().getValue(DirectionalBlock.FACING);
    }

    /** Side of the missile the seat is on. */
    public Direction getSeatSide() {
        if (seatSide == null || seatSide.getAxis() == getDirection().getAxis()) {
            return getDirection().getAxis().isVertical() ? Direction.NORTH : Direction.UP;
        }
        return seatSide;
    }

    public int getLockHeight() {
        return lockHeight;
    }

    public int getGroupId() {
        return groupId;
    }

    public int getGroupIndex() {
        return groupIndex;
    }

    public int getFiringDelay() {
        return firingDelay;
    }

    // ---- missile

    @Override
    protected boolean accepts(ItemStack stack) {
        return super.accepts(stack) && !isMissileInTheWay();
    }

    /** The last missile needs to be gone before the next one fits. */
    private boolean isMissileInTheWay() {
        return level != null && !level.isClientSide
            && !level.getEntitiesOfClass(MissileEntity.class, new AABB(worldPosition).expandTowards(0, 4, 0), Entity::isAlive).isEmpty();
    }

    @Override
    public boolean use(Player player, InteractionHand hand, ItemStack stack) {
        return swapMissile(player, hand, stack);
    }

    // ---- ticking

    @Override
    public void serverTick(ServerLevel level) {
        super.serverTick(level);
        if (queued != null && --countdown <= 0) {
            LaunchOrder order = queued;
            queued = null;
            if (!check(order).blocking()) {
                fire(level, order);
            }
            changed();
        }
        if (ticks % SEAT_INTERVAL == 0) {
            updateSeat(level);
        }
    }

    private void updateSeat(ServerLevel level) {
        boolean wanted = !inventory.getStackInSlot(MISSILE).isEmpty();
        if (seat != null && (seat.isRemoved() || !wanted)) {
            seat.ejectPassengers();
            seat.discard();
            seat = null;
        }
        if (wanted && seat == null) {
            seat = new PlayerSeatEntity(ICBMEntities.MISSILE_SEAT.get(), level);
            seat.setPos(Vec3.atCenterOf(worldPosition).add(Vec3.atLowerCornerOf(getDirection().getNormal()).scale(0.5)));
            seat.setHost(worldPosition, getDirection(), getSeatSide());
            level.addFreshEntity(seat);
        }
    }

    @Override
    public boolean ownsSeat(PlayerSeatEntity seat) {
        return this.seat == seat;
    }

    // ---- launching

    @Override
    public LaunchStatus check(LaunchOrder order) {
        Vec3 target = order.target();
        if (target == null) {
            return LaunchStatus.NO_TARGET;
        }
        double x = Math.abs(target.x - (worldPosition.getX() + 0.5)), z = Math.abs(target.z - (worldPosition.getZ() + 0.5));
        if (x < MIN_RANGE && z < MIN_RANGE) {
            return LaunchStatus.TOO_CLOSE;
        }
        if (Math.max(x, z) > ICBMConfig.LAUNCHER_RANGE.get()) {
            return LaunchStatus.TOO_FAR;
        }
        if (!energy.has(getActionCost())) {
            return LaunchStatus.NO_POWER;
        }
        if (inventory.getStackInSlot(MISSILE).isEmpty()) {
            return LaunchStatus.NO_MISSILE;
        }
        return queued != null ? LaunchStatus.delayed(countdown, true) : LaunchStatus.READY;
    }

    @Override
    public LaunchStatus launch(LaunchOrder order) {
        LaunchStatus status = check(order);
        if (status.blocking() || !(level instanceof ServerLevel serverLevel)) {
            return status;
        }
        if (firingDelay > 0) {
            queued = order;
            countdown = firingDelay;
            setChanged();
            return LaunchStatus.delayed(firingDelay, false);
        }
        return fire(serverLevel, order);
    }

    private LaunchStatus fire(ServerLevel level, LaunchOrder order) {
        ItemStack stack = inventory.getStackInSlot(MISSILE);
        Direction direction = getDirection();
        MissileEntity missile = ((MissileItem) stack.getItem()).createMissile(level, stack);
        order.brief(missile);
        missile.setPos(getMissilePosition(direction));
        missile.faceTowards(Vec3.atLowerCornerOf(direction.getNormal()));
        missile.setTarget(scatter(order.target(), order.launchers()));
        missile.setBurstHeight(BURST_HEIGHT);
        missile.setFlightLogic(createFlight(direction));
        missile.launch();
        if (!level.addFreshEntity(missile)) {
            return LaunchStatus.SPAWN_FAILED;
        }
        inventory.setStackInSlot(MISSILE, ItemStack.EMPTY);
        energy.consume(getActionCost());
        if (seat != null) {
            for (Entity rider : List.copyOf(seat.getPassengers())) {
                rider.stopRiding();
                rider.startRiding(missile, true);
            }
        }
        return LaunchStatus.LAUNCHED;
    }

    private Vec3 getMissilePosition(Direction direction) {
        Vec3 center = Vec3.atCenterOf(worldPosition);
        return switch (direction) {
            case DOWN -> center.add(0, -3.1, 0);
            case UP -> center.add(0, 2.6, 0);
            default -> center.add(direction.getStepX() * 2.8, -0.2, direction.getStepZ() * 2.8);
        };
    }

    private FlightLogic createFlight(Direction direction) {
        FlightLogic flight = new FlightLogic.Warmup(WARMUP);
        if (direction == Direction.UP) {
            flight.then(new FlightLogic.Move(direction, SLOW_CLIMB, 0.005)).then(new FlightLogic.Move(direction, lockHeight - SLOW_CLIMB, 0.1));
        } else {
            flight.then(new FlightLogic.Move(direction, lockHeight, 0.2));
        }
        return flight.then(new FlightLogic.Arc());
    }

    @Override
    public float getInaccuracy(Vec3 target, int launchers) {
        double range = ICBMConfig.LAUNCHER_RANGE.get();
        double far = target.distanceToSqr(Vec3.atCenterOf(worldPosition)) / (range * range);
        return (float) (ICBMConfig.LAUNCHER_INACCURACY.get() + far * ICBMConfig.LAUNCHER_INACCURACY_DISTANCE.get()
            + Math.max(0, launchers - 1) * ICBMConfig.LAUNCHER_INACCURACY_LAUNCHERS.get());
    }

    private Vec3 scatter(Vec3 target, int launchers) {
        double distance = getInaccuracy(target, launchers) * level.random.nextFloat(), angle = level.random.nextFloat() * Math.PI * 2;
        return target.add(Math.sin(angle) * distance, 0, Math.cos(angle) * distance);
    }

    // ---- data

    @Override
    public void change(Setting setting, String value, ServerPlayer player) {
        if (setting == Setting.ROTATE_SEAT) {
            // Clockwise when looking at the pad, the other way with "left"
            boolean clockwise = getDirection().getAxisDirection() == Direction.AxisDirection.POSITIVE;
            clockwise ^= value.equals("left");
            Direction side = getSeatSide();
            seatSide = clockwise ? side.getClockWise(getDirection().getAxis()) : side.getCounterClockWise(getDirection().getAxis());
            if (seat != null) {
                seat.setHost(worldPosition, getDirection(), seatSide);
            }
            changed();
            return;
        }
        Integer number = Setting.parseInt(value);
        if (number == null) {
            return;
        }
        switch (setting) {
            case LOCK_HEIGHT -> lockHeight = Math.clamp(number, 0, MAX_LOCK_HEIGHT);
            case GROUP_ID -> groupId = Math.max(-1, number);
            case GROUP_INDEX -> groupIndex = Math.max(-1, number);
            case FIRING_DELAY -> firingDelay = Math.clamp(number, 0, MAX_DELAY);
            default -> {
                return;
            }
        }
        setChanged();
    }

    private void saveSettings(CompoundTag tag) {
        tag.putInt("lock_height", lockHeight);
        tag.putInt("group_id", groupId);
        tag.putInt("group_index", groupIndex);
        tag.putInt("firing_delay", firingDelay);
    }

    private void loadSettings(CompoundTag tag) {
        lockHeight = tag.getInt("lock_height");
        groupId = tag.getInt("group_id");
        groupIndex = tag.getInt("group_index");
        firingDelay = tag.getInt("firing_delay");
    }

    @Override
    public CompoundTag saveStatus(HolderLookup.Provider registries) {
        CompoundTag tag = super.saveStatus(registries);
        saveSettings(tag);
        return tag;
    }

    @Override
    public void loadStatus(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadStatus(tag, registries);
        loadSettings(tag);
    }

    @Override
    protected void saveLook(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveLook(tag, registries);
        tag.putString("seat_side", getSeatSide().getSerializedName());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveSettings(tag);
        tag.putString("seat_side", getSeatSide().getSerializedName());
        if (queued != null) {
            tag.put("queued", queued.save());
            tag.putInt("countdown", countdown);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("lock_height")) {
            loadSettings(tag);
        }
        seatSide = Direction.byName(tag.getString("seat_side"));
        if (tag.contains("queued")) {
            queued = LaunchOrder.load(tag.getCompound("queued"));
            countdown = tag.getInt("countdown");
        }
    }
}
