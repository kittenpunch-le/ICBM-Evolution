package icbm.evo.missile;

import icbm.evo.ICBMConfig;
import icbm.evo.entity.MissileEntity;
import icbm.evo.util.VecCodecs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.function.Supplier;

/** Steers a missile for part of its flight. Steps can be chained with {@link #then}. Server only. */
public abstract class FlightLogic {
    private static final Map<String, Supplier<FlightLogic>> TYPES = Map.of(
        "warmup", () -> new Warmup(0),
        "move", () -> new Move(Vec3.ZERO, 0, 0),
        "arc", Arc::new,
        "coast", () -> new Coast(0),
        "direct", () -> new Direct(0),
        "follow", () -> new Follow(0));

    @Nullable
    private FlightLogic next;

    protected abstract String getId();

    /** Adds a step to run once this one, and all steps already added, are done. */
    public FlightLogic then(FlightLogic step) {
        if (next == null) {
            next = step;
        } else {
            next.then(step);
        }
        return this;
    }

    @Nullable
    public FlightLogic getNext() {
        return next;
    }

    public void start(MissileEntity missile) {
    }

    public abstract void tick(MissileEntity missile);

    public boolean isDone() {
        return false;
    }

    /** Whether the engine burns: smoke, sound and no drag or gravity. */
    public abstract boolean isEngineRunning();

    /** Still on the pad, waiting for the engine to start. */
    public boolean isWarmingUp() {
        return false;
    }

    /** Whether drag and gravity slow the missile. */
    public boolean isFalling() {
        return false;
    }

    /** Whether a homing missile may leave this step to chase something. */
    public boolean canInterrupt() {
        return true;
    }

    protected void write(CompoundTag tag) {
    }

    protected void read(CompoundTag tag) {
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", getId());
        write(tag);
        if (next != null) {
            tag.put("next", next.save());
        }
        return tag;
    }

    @Nullable
    public static FlightLogic load(CompoundTag tag) {
        Supplier<FlightLogic> type = TYPES.get(tag.getString("id"));
        if (type == null) {
            return null;
        }
        FlightLogic logic = type.get();
        logic.read(tag);
        if (tag.contains("next", Tag.TAG_COMPOUND)) {
            logic.next = load(tag.getCompound("next"));
        }
        return logic;
    }

    /** Sits on the pad while smoke builds up. */
    public static class Warmup extends FlightLogic {
        private int timer;

        public Warmup(int ticks) {
            this.timer = ticks;
        }

        @Override
        protected String getId() {
            return "warmup";
        }

        @Override
        public void tick(MissileEntity missile) {
            timer--;
        }

        @Override
        public boolean isDone() {
            return timer <= 0;
        }

        @Override
        public boolean isEngineRunning() {
            return timer < 0;
        }

        @Override
        public boolean isWarmingUp() {
            return timer > 0;
        }

        @Override
        public boolean canInterrupt() {
            return timer < 0;
        }

        @Override
        protected void write(CompoundTag tag) {
            tag.putInt("timer", timer);
        }

        @Override
        protected void read(CompoundTag tag) {
            timer = tag.getInt("timer");
        }
    }

    /** Speeds up in one direction until it has covered some distance. */
    public static class Move extends FlightLogic {
        private Vec3 direction;
        private double distance;
        private double acceleration;

        public Move(Vec3 direction, double distance, double acceleration) {
            this.direction = direction;
            this.distance = distance;
            this.acceleration = acceleration;
        }

        public Move(Direction direction, double distance, double acceleration) {
            this(Vec3.atLowerCornerOf(direction.getNormal()), distance, acceleration);
        }

        @Override
        protected String getId() {
            return "move";
        }

        @Override
        public void tick(MissileEntity missile) {
            if (!isDone()) {
                missile.setDeltaMovement(missile.getDeltaMovement().add(direction.scale(acceleration)));
                distance -= direction.dot(missile.getDeltaMovement());
            }
        }

        @Override
        public boolean isDone() {
            return distance <= 0;
        }

        @Override
        public boolean isEngineRunning() {
            return true;
        }

        @Override
        protected void write(CompoundTag tag) {
            VecCodecs.put(tag, "direction", direction);
            tag.putDouble("distance", distance);
            tag.putDouble("acceleration", acceleration);
        }

        @Override
        protected void read(CompoundTag tag) {
            Vec3 saved = VecCodecs.get(tag, "direction");
            direction = saved == null ? Vec3.ZERO : saved;
            distance = tag.getDouble("distance");
            acceleration = tag.getDouble("acceleration");
        }
    }

    /** Flies a high arc to the target. Long trips climb out of the world and are handed to the {@link MissileTracker}. */
    public static class Arc extends FlightLogic {
        private static final double MAX_HEIGHT = 1000;

        private boolean started;
        private boolean climbing;
        private boolean trackerRefused;
        private double acceleration;

        @Override
        protected String getId() {
            return "arc";
        }

        @Override
        public void tick(MissileEntity missile) {
            Vec3 target = missile.getTarget();
            if (target == null) {
                return;
            }
            if (!started || climbing && missile.hasPlayerRiding()) {
                started = true;
                plan(missile, target);
                return;
            }
            Vec3 motion = missile.getDeltaMovement();
            if (!climbing) {
                motion = motion.subtract(0, acceleration, 0);
            }
            if (Math.abs(missile.getX() - target.x) <= 0.1 && Math.abs(missile.getZ() - target.z) <= 0.1) {
                motion = new Vec3(0, motion.y, 0);
            }
            missile.setDeltaMovement(motion);
            missile.faceTowards(motion);
            if (!trackerRefused && shouldLeaveWorld(missile, motion)) {
                trackerRefused = !MissileTracker.get((ServerLevel) missile.level()).add(missile, target);
            }
        }

        private void plan(MissileEntity missile, Vec3 target) {
            Vec3 path = target.subtract(missile.position());
            double distance = path.horizontalDistance();
            climbing = distance >= ICBMConfig.MISSILE_ARC_LIMIT.get() && !missile.hasPlayerRiding();
            Vec3 motion;
            if (climbing) {
                motion = new Vec3(path.x / distance * 0.05, 2, path.z / distance * 0.05);
            } else {
                // The formula falls apart when the target is right underneath
                double span = Math.max(2, distance);
                double height = Math.min(MAX_HEIGHT, (distance > 100 ? 160 : 0) + span * (distance > 1000 ? 3 : 1));
                double time = Math.ceil(2 * span);
                acceleration = 2 * height * (1 - 1 / span) / (span * span);
                motion = new Vec3(path.x / time, acceleration * time / 2, path.z / time);
            }
            missile.setDeltaMovement(motion);
            missile.faceTowards(motion);
        }

        private boolean shouldLeaveWorld(MissileEntity missile, Vec3 motion) {
            if (missile.hasPlayerRiding()) {
                return false;
            }
            if (missile.getY() >= ICBMConfig.MISSILE_SIM_EXIT.get()) {
                return true;
            }
            // Entities freeze when they fly into a chunk that is not ticking
            ServerLevel level = (ServerLevel) missile.level();
            Vec3 ahead = missile.position().add(motion.scale(2));
            return !level.isPositionEntityTicking(BlockPos.containing(ahead));
        }

        @Override
        public boolean isEngineRunning() {
            return started;
        }

        @Override
        public boolean canInterrupt() {
            return started;
        }

        @Override
        protected void write(CompoundTag tag) {
            tag.putBoolean("started", started);
            tag.putBoolean("climbing", climbing);
            tag.putDouble("acceleration", acceleration);
        }

        @Override
        protected void read(CompoundTag tag) {
            started = tag.getBoolean("started");
            climbing = tag.getBoolean("climbing");
            acceleration = tag.getDouble("acceleration");
        }
    }

    /** Keeps going the way it is headed until the fuel is gone, then falls. */
    public static class Coast extends FlightLogic {
        protected int fuel;

        public Coast(int fuel) {
            this.fuel = fuel;
        }

        @Override
        protected String getId() {
            return "coast";
        }

        @Override
        public void tick(MissileEntity missile) {
            fuel--;
            if (fuel > 0) {
                missile.faceTowards(missile.getDeltaMovement());
            }
        }

        @Override
        public boolean isEngineRunning() {
            return fuel > 0;
        }

        @Override
        public boolean isFalling() {
            return fuel <= 0;
        }

        @Override
        protected void write(CompoundTag tag) {
            tag.putInt("fuel", fuel);
        }

        @Override
        protected void read(CompoundTag tag) {
            fuel = tag.getInt("fuel");
        }
    }

    /** Flies in a straight line at the target. */
    public static class Direct extends Coast {
        public Direct(int fuel) {
            super(fuel);
        }

        @Override
        protected String getId() {
            return "direct";
        }

        @Override
        public void start(MissileEntity missile) {
            aim(missile, ICBMConfig.MISSILE_DIRECT_SPEED.get());
        }

        protected static void aim(MissileEntity missile, double speed) {
            Vec3 target = missile.getTarget();
            if (target != null) {
                Vec3 path = target.subtract(missile.position());
                if (path.lengthSqr() > 1.0E-6) {
                    missile.setDeltaMovement(path.normalize().scale(Mth.clamp(speed, 0.01, 20)));
                    missile.faceTowards(path);
                }
            }
        }
    }

    /** Turns towards a moving target every tick. */
    public static class Follow extends Direct {
        public Follow(int fuel) {
            super(fuel);
        }

        @Override
        protected String getId() {
            return "follow";
        }

        @Override
        public void start(MissileEntity missile) {
        }

        @Override
        public void tick(MissileEntity missile) {
            super.tick(missile);
            if (fuel > 0) {
                aim(missile, ICBMConfig.SAM_SPEED.get());
            }
        }
    }
}
